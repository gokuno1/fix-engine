package com.fixprotocol.transport;

import com.fixprotocol.application.FIXApplication;
import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.parser.FIXParseException;
import com.fixprotocol.parser.FIXParser;
import com.fixprotocol.session.SessionID;
import com.fixprotocol.session.SessionState;
import com.fixprotocol.session.store.OutboundMessageStore;
import com.fixprotocol.session.store.SessionStore;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Session-layer handler that wraps {@link FIXConnectionHandler} with sequence
 * tracking, heartbeat, TestRequest response, and Logout handling. Uses
 * {@link SessionStore} for persistence. Does not block I/O threads; heartbeat
 * and timeout checks run on a shared scheduler.
 */
@Slf4j
public class FIXSessionHandler {

    private static final int DEFAULT_HEART_BT_INT = 30;
    private static final double RECEIVE_TIMEOUT_MULTIPLIER = 1.5;
    private static final String BEGIN_STRING = "FIX.4.4";

    private final FIXConnectionHandler handler;
    private final FIXApplication application;
    private final SessionStore store;
    private final OutboundMessageStore outboundStore;
    private final char delimiter;
    private final FIXParser parserForReplay;
    private final Object writeLock = new Object();

    private volatile SessionID sessionId;
    private volatile SessionState state;
    private volatile long lastSentTimeMillis;
    private volatile long lastReceivedTimeMillis;
    private volatile boolean loggedOut;
    private volatile boolean closed;
    private volatile String pendingTestReqId;
    private volatile long testRequestSentTimeMillis;
    private volatile boolean logoutSent;

    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> heartbeatTask;
    private volatile int heartBeatIntSec = DEFAULT_HEART_BT_INT;

    public FIXSessionHandler(FIXConnectionHandler handler, FIXApplication application, SessionStore store) {
        this(handler, application, store, new com.fixprotocol.session.store.NoOpOutboundMessageStore());
    }

    public FIXSessionHandler(FIXConnectionHandler handler, FIXApplication application, SessionStore store,
                            OutboundMessageStore outboundStore) {
        this.handler = Objects.requireNonNull(handler);
        this.application = Objects.requireNonNull(application);
        this.store = Objects.requireNonNull(store);
        this.outboundStore = outboundStore != null ? outboundStore : new com.fixprotocol.session.store.NoOpOutboundMessageStore();
        this.delimiter = handler.getDelimiter();
        this.parserForReplay = new FIXParser(false);
    }

    /**
     * Processes one inbound message: validates sequence, handles admin types
     * (TestRequest, Logout, Heartbeat), and delegates others to the application.
     *
     * @return true to continue the session, false if session should end (e.g. Logout)
     * @throws IOException       on I/O error
     * @throws FIXParseException on parse error
     */
    public boolean processOneMessage() throws IOException, FIXParseException {
        FIXMessage msg = handler.readMessage();
        if (msg == null) {
            return false;
        }

        if (sessionId == null) {
            sessionId = SessionID.fromMessage(msg);
            int heartBtInt = msg.getFieldAsInt(FixTags.HEART_BT_INT, DEFAULT_HEART_BT_INT);
            int firstSeq = msg.getMsgSeqNum();
            state = store.getOrCreate(sessionId, firstSeq + 1, firstSeq, heartBtInt);
            heartBeatIntSec = state.getHeartBeatIntSec();
            startHeartbeatTasks();
        }

        lastReceivedTimeMillis = System.currentTimeMillis();
        pendingTestReqId = null;

        int seq = msg.getMsgSeqNum();
        int expected = state.getNextExpectedIncomingSeqNum();

        if (seq < expected) {
            boolean possDup = "Y".equals(msg.getField(FixTags.POSS_DUP_FLAG));
            if (!possDup) {
                log.error("Sequence lower than expected without PossDupFlag: session={}, seq={}, expected={}; sending Logout and closing", sessionId, seq, expected);
                sendLogoutAndClose("MsgSeqNum too low, poss dup not set");
                return false;
            }
            if (!msg.hasField(FixTags.ORIG_SENDING_TIME)) {
                log.warn("Duplicate message (PossDupFlag=Y) missing OrigSendingTime: session={}, seq={}", sessionId, seq);
            }
            log.debug("Duplicate message ignored: session={}, seq={}, expected={}", sessionId, seq, expected);
            return true;
        }

        if (seq > expected) {
            // TODO (next phase): full Resend Request handling and Gap fill (Sequence Reset 35=4)
            log.info("Sequence gap detected: session={}, expected={}, received={}; sending ResendRequest", sessionId, expected, seq);
            sendResendRequest(expected, 0);
            return true;
        }

        state.incrementExpectedIncoming();
        persistState();

        String msgType = msg.getMsgType();

        if (MsgType.TEST_REQUEST.equals(msgType)) {
            handleTestRequest(msg);
            return true;
        }

        if (MsgType.LOGOUT.equals(msgType)) {
            handleLogoutReceived(msg);
            return false;
        }

        if (MsgType.HEARTBEAT.equals(msgType)) {
            return true;
        }

        if (MsgType.RESEND_REQUEST.equals(msgType)) {
            handleResendRequest(msg);
            return true;
        }

        FIXMessage response = application.fromAdmin(msg, sessionId);
        if (response != null) {
            sendFromSession(response);
        }
        return true;
    }

    /**
     * Initializes session state for an initiator (client) before sending the first message.
     * Call this before {@link #sendFromSession(FIXMessage)} when the first message is outbound (e.g. Logon).
     * The initiator will send seq 1 and expect the first incoming (Logon ack) to have seq 2.
     *
     * @param sessionId       session identifier (our SenderCompID, their TargetCompID)
     * @param heartBeatIntSec heartbeat interval in seconds (e.g. from config or default 30)
     */
    public void createSessionAsInitiator(SessionID sessionId, int heartBeatIntSec) {
        if (this.sessionId != null) {
            return;
        }
        this.sessionId = sessionId;
        this.state = store.getOrCreate(sessionId, 1, 2, heartBeatIntSec);
        this.heartBeatIntSec = state.getHeartBeatIntSec();
        startHeartbeatTasks();
    }

    /**
     * Sends a message from the session layer: assigns sequence number, persists outbound
     * (if store present), persists session state, then writes. Message is persisted
     * before writing to the socket.
     */
    public void sendFromSession(FIXMessage message) throws IOException {
        if (loggedOut || closed || state == null) {
            return;
        }
        synchronized (writeLock) {
            if (loggedOut || closed || state == null) {
                return;
            }
            int seq = state.getAndIncrementOutgoing();
            message.setMsgSeqNum(seq);
            LocalDateTime sendingTime = LocalDateTime.now();
            message.setSendingTime(sendingTime);
            ensureHeader(message);
            String raw = handler.buildRaw(message);
            String sendingTimeStr = message.getSendingTime();
            String msgType = message.getMsgType();
            outboundStore.save(sessionId, seq, raw, sendingTimeStr != null ? sendingTimeStr : "", msgType != null ? msgType : "");
            store.save(sessionId, state);
            handler.writeRaw(raw);
            lastSentTimeMillis = System.currentTimeMillis();
        }
    }

    /**
     * Sends a session-level message (Heartbeat, TestRequest, ResendRequest, Logout) with correct routing and seq.
     */
    private void sendSessionMessage(String msgType, Integer testReqIdTagValue) throws IOException {
        FIXMessage msg = new FIXMessage();
        msg.setBeginString(BEGIN_STRING);
        msg.setMsgType(msgType);
        msg.setSenderCompID(sessionId.getTargetCompID());
        msg.setTargetCompID(sessionId.getSenderCompID());
        if (testReqIdTagValue != null) {
            msg.setField(FixTags.TEST_REQ_ID, testReqIdTagValue.toString());
        }
        sendFromSession(msg);
    }

    private void ensureHeader(FIXMessage message) {
        if (message.getBeginString() == null) {
            message.setBeginString(BEGIN_STRING);
        }
        if (message.getSenderCompID() == null) {
            message.setSenderCompID(sessionId.getTargetCompID());
        }
        if (message.getTargetCompID() == null) {
            message.setTargetCompID(sessionId.getSenderCompID());
        }
    }

    private void handleTestRequest(FIXMessage msg) {
        String testReqId = msg.getField(FixTags.TEST_REQ_ID);
        if (testReqId == null) {
            testReqId = "";
        }
        try {
            FIXMessage hb = new FIXMessage();
            hb.setBeginString(BEGIN_STRING);
            hb.setMsgType(MsgType.HEARTBEAT);
            hb.setSenderCompID(sessionId.getTargetCompID());
            hb.setTargetCompID(sessionId.getSenderCompID());
            hb.setField(FixTags.TEST_REQ_ID, testReqId);
            sendFromSession(hb);
        } catch (IOException e) {
            log.warn("Failed to send Heartbeat in response to TestRequest: {}", e.getMessage());
        }
    }

    private void sendResendRequest(int beginSeqNo, int endSeqNo) {
        try {
            FIXMessage rr = new FIXMessage();
            rr.setBeginString(BEGIN_STRING);
            rr.setMsgType(MsgType.RESEND_REQUEST);
            rr.setSenderCompID(sessionId.getTargetCompID());
            rr.setTargetCompID(sessionId.getSenderCompID());
            rr.setField(FixTags.BEGIN_SEQ_NO, beginSeqNo);
            rr.setField(FixTags.END_SEQ_NO, endSeqNo);
            sendFromSession(rr);
            log.info("ResendRequest sent: session={}, BeginSeqNo={}, EndSeqNo={}", sessionId, beginSeqNo, endSeqNo);
        } catch (IOException e) {
            log.warn("Failed to send ResendRequest: {}", e.getMessage());
        }
    }

    /**
     * Handles incoming ResendRequest (35=2): resends stored messages with PossDupFlag=Y and
     * OrigSendingTime, or sends GapFill (35=4) for missing ranges. Replay does not increment
     * nextOutgoingSeqNum; GapFill consumes a new sequence number.
     */
    private void handleResendRequest(FIXMessage msg) {
        int beginSeqNo = msg.getFieldAsInt(FixTags.BEGIN_SEQ_NO, 0);
        int endSeqNo = msg.getFieldAsInt(FixTags.END_SEQ_NO, 0);
        if (endSeqNo == 0) {
            endSeqNo = outboundStore.getLastSentSeqNum(sessionId).orElse(beginSeqNo);
        }
        if (beginSeqNo <= 0 || endSeqNo < beginSeqNo) {
            log.warn("Invalid ResendRequest range: session={}, begin={}, end={}", sessionId, beginSeqNo, endSeqNo);
            return;
        }
        List<Integer> missing = new ArrayList<>();
        synchronized (writeLock) {
            if (loggedOut || closed || state == null) {
                return;
            }
            for (int seq = beginSeqNo; seq <= endSeqNo; seq++) {
                Optional<OutboundMessageStore.OutboundMessageRecord> record = outboundStore.findBySessionAndSeq(sessionId, seq);
                if (record.isPresent()) {
                    try {
                        sendReplay(record.get());
                    } catch (IOException e) {
                        log.warn("Replay failed for seq {}: {}", seq, e.getMessage());
                        missing.add(seq);
                    }
                } else {
                    missing.add(seq);
                }
            }
            for (int[] range : coalesceGaps(missing)) {
                int newSeqNo = range[1] + 1;
                try {
                    sendGapFill(newSeqNo);
                } catch (IOException e) {
                    log.warn("GapFill send failed for NewSeqNo={}: {}", newSeqNo, e.getMessage());
                }
            }
        }
        log.info("ResendRequest handled: session={}, range={}..{}, replayed, gaps filled", sessionId, beginSeqNo, endSeqNo);
    }

    /**
     * Resends one stored message with PossDupFlag=Y and OrigSendingTime. Does not increment nextOutgoingSeqNum.
     */
    private void sendReplay(OutboundMessageStore.OutboundMessageRecord record) throws IOException {
        FIXMessage replayed = parserForReplay.parse(record.getRawMessage(), false);
        replayed.setField(FixTags.POSS_DUP_FLAG, "Y");
        replayed.setField(FixTags.ORIG_SENDING_TIME, record.getSendingTime());
        replayed.setSendingTime(LocalDateTime.now());
        String raw = handler.buildRaw(replayed);
        handler.writeRaw(raw);
        lastSentTimeMillis = System.currentTimeMillis();
    }

    /**
     * Sends SequenceReset (35=4) with GapFillFlag=Y and NewSeqNo. Consumes a new outgoing sequence number.
     */
    private void sendGapFill(int newSeqNo) throws IOException {
        FIXMessage gapFill = new FIXMessage();
        gapFill.setBeginString(BEGIN_STRING);
        gapFill.setMsgType(MsgType.SEQUENCE_RESET);
        gapFill.setSenderCompID(sessionId.getTargetCompID());
        gapFill.setTargetCompID(sessionId.getSenderCompID());
        gapFill.setField(FixTags.GAP_FILL_FLAG, "Y");
        gapFill.setField(FixTags.NEW_SEQ_NO, newSeqNo);
        sendFromSession(gapFill);
        log.info("GapFill sent: session={}, NewSeqNo={}", sessionId, newSeqNo);
    }

    /**
     * Coalesces contiguous missing sequence numbers into [start, end] ranges.
     */
    private static List<int[]> coalesceGaps(List<Integer> missing) {
        if (missing.isEmpty()) {
            return List.of();
        }
        List<int[]> ranges = new ArrayList<>();
        int start = missing.get(0);
        int end = start;
        for (int i = 1; i < missing.size(); i++) {
            int seq = missing.get(i);
            if (seq == end + 1) {
                end = seq;
            } else {
                ranges.add(new int[] { start, end });
                start = seq;
                end = seq;
            }
        }
        ranges.add(new int[] { start, end });
        return ranges;
    }

    private void handleLogoutReceived(FIXMessage msg) {
        log.info("Logout received: session={}", sessionId);
        loggedOut = true;
        try {
            if (!logoutSent) {
                FIXMessage logout = new FIXMessage();
                logout.setBeginString(BEGIN_STRING);
                logout.setMsgType(MsgType.LOGOUT);
                logout.setSenderCompID(sessionId.getTargetCompID());
                logout.setTargetCompID(sessionId.getSenderCompID());
                sendFromSession(logout);
                logoutSent = true;
            }
            handler.getConnection().getOutputStream().flush();
        } catch (IOException e) {
            log.warn("Error sending Logout response or flushing: {}", e.getMessage());
        } finally {
            closeConnection();
        }
    }

    /**
     * Sends Logout and closes the connection (e.g. on internal error).
     */
    public void sendLogoutAndClose(String reason) {
        loggedOut = true;
        try {
            if (!logoutSent && state != null) {
                FIXMessage logout = new FIXMessage();
                logout.setBeginString(BEGIN_STRING);
                logout.setMsgType(MsgType.LOGOUT);
                logout.setSenderCompID(sessionId.getTargetCompID());
                logout.setTargetCompID(sessionId.getSenderCompID());
                if (reason != null && !reason.isEmpty()) {
                    logout.setField(FixTags.TEXT, reason);
                }
                sendFromSession(logout);
                logoutSent = true;
                handler.getConnection().getOutputStream().flush();
            }
        } catch (IOException e) {
            log.warn("Error sending Logout: {}", e.getMessage());
        } finally {
            closeConnection();
        }
    }

    private void closeConnection() {
        if (closed) {
            return;
        }
        closed = true;
        stopHeartbeatTasks();
        try {
            handler.getConnection().close();
        } catch (Exception e) {
            log.debug("Error closing connection: {}", e.getMessage());
        }
    }

    private void startHeartbeatTasks() {
        if (scheduler != null) {
            return;
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "fix-session-heartbeat-" + sessionId);
            t.setDaemon(true);
            return t;
        });
        long intervalMs = Math.max(1000L, heartBeatIntSec * 1000L);
        heartbeatTask = scheduler.scheduleAtFixedRate(this::heartbeatTick, intervalMs, intervalMs, TimeUnit.MILLISECONDS);
    }

    private void heartbeatTick() {
        if (closed || loggedOut) {
            return;
        }
        long now = System.currentTimeMillis();
        long sendIdleMs = now - lastSentTimeMillis;
        long recvIdleMs = now - lastReceivedTimeMillis;
        int heartBtMs = heartBeatIntSec * 1000;
        long recvTimeoutMs = (long) (RECEIVE_TIMEOUT_MULTIPLIER * heartBtMs);

        if (sendIdleMs >= heartBtMs) {
            try {
                log.debug("Sending Heartbeat (idle {} ms): session={}", sendIdleMs, sessionId);
                sendSessionMessage(MsgType.HEARTBEAT, null);
            } catch (IOException e) {
                log.warn("Heartbeat send failed: {}", e.getMessage());
            }
        }

        if (pendingTestReqId != null) {
            if (now - testRequestSentTimeMillis > heartBtMs) {
                log.warn("Heartbeat timeout: no response to TestRequest after {} ms; session={}", heartBtMs, sessionId);
                sendLogoutAndClose("Heartbeat timeout");
            }
        } else if (recvIdleMs >= recvTimeoutMs) {
            String testReqId = UUID.randomUUID().toString();
            pendingTestReqId = testReqId;
            testRequestSentTimeMillis = now;
            try {
                log.info("Sending TestRequest (no inbound for {} ms): session={}", recvIdleMs, sessionId);
                FIXMessage tr = new FIXMessage();
                tr.setBeginString(BEGIN_STRING);
                tr.setMsgType(MsgType.TEST_REQUEST);
                tr.setSenderCompID(sessionId.getTargetCompID());
                tr.setTargetCompID(sessionId.getSenderCompID());
                tr.setField(FixTags.TEST_REQ_ID, testReqId);
                sendFromSession(tr);
            } catch (IOException e) {
                log.warn("TestRequest send failed: {}", e.getMessage());
            }
        }
    }

    private void stopHeartbeatTasks() {
        if (heartbeatTask != null) {
            heartbeatTask.cancel(false);
            heartbeatTask = null;
        }
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                scheduler.awaitTermination(2, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            scheduler = null;
        }
    }

    private void persistState() {
        if (sessionId != null && state != null) {
            store.save(sessionId, state);
        }
    }

    public boolean isClosed() {
        return closed;
    }

    public boolean isLoggedOut() {
        return loggedOut;
    }

    public SessionID getSessionId() {
        return sessionId;
    }

    public FIXConnectionHandler getHandler() {
        return handler;
    }
}
