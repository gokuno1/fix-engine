package com.fixprotocol.transport;

import com.fixprotocol.application.FIXApplication;
import com.fixprotocol.application.LogonAckApplication;
import com.fixprotocol.application.NoOpApplication;
import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.session.SessionID;
import com.fixprotocol.session.store.FixSessionRepository;
import com.fixprotocol.session.store.SessionStore;
import com.fixprotocol.session.store.SessionStoreConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Phase 5: Full local integration test.
 * Acceptor on localhost, initiator connects, client sends Logon,
 * server frames → parses → application (Logon ack) → builder → TCP,
 * client reads and asserts.
 */
@SpringBootTest(classes = SessionStoreConfig.class)
@DisplayName("FIX Session Integration Tests (Phase 5)")
class FIXSessionIntegrationTest {

    private static final char PIPE = '|';

    @Autowired
    private SessionStore sessionStore;

    @Autowired
    private FixSessionRepository fixSessionRepository;

    @BeforeEach
    void clearSessionStore() {
        fixSessionRepository.deleteAll();
    }

    /** Reads until a TestRequest (35=1) is received (skips Heartbeats etc.). */
    private static FIXMessage readUntilTestRequest(FIXConnectionHandler handler) throws IOException {
        for (int i = 0; i < 15; i++) {
            FIXMessage m = handler.readMessage();
            if (m == null) {
                return null;
            }
            if (MsgType.TEST_REQUEST.equals(m.getMsgType())) {
                return m;
            }
        }
        return null;
    }

    /** Reads until a Heartbeat with the given TestReqID is received (skips idle Heartbeats without 112). */
    private static FIXMessage readUntilHeartbeatWithTestReqId(FIXConnectionHandler handler, String testReqId) throws IOException {
        for (int i = 0; i < 20; i++) {
            FIXMessage m = handler.readMessage();
            if (m == null) {
                return null;
            }
            if (MsgType.HEARTBEAT.equals(m.getMsgType()) && testReqId.equals(m.getField(FixTags.TEST_REQ_ID))) {
                return m;
            }
        }
        return null;
    }

    /** Reads until a Logout (35=5) is received (skips Heartbeats etc.). */
    private static FIXMessage readUntilLogout(FIXConnectionHandler handler) throws IOException {
        for (int i = 0; i < 15; i++) {
            FIXMessage m = handler.readMessage();
            if (m == null) {
                return null;
            }
            if (MsgType.LOGOUT.equals(m.getMsgType())) {
                return m;
            }
        }
        return null;
    }

    private static FIXMessage createLogonMessage(String sender, String target) {
        FIXMessage m = new FIXMessage();
        m.setMsgType(MsgType.LOGON);
        m.setSenderCompID(sender);
        m.setTargetCompID(target);
        m.setMsgSeqNum(1);
        m.setSendingTime(LocalDateTime.of(2026, 2, 7, 10, 0, 0));
        m.setField(FixTags.ENCRYPT_METHOD, 0);
        m.setField(FixTags.HEART_BT_INT, 30);
        return m;
    }

    @Nested
    @DisplayName("Original flow (no session layer)")
    class OriginalFlow {

        @Test
        @DisplayName("Full flow: client Logon → server application sends Logon ack → client asserts")
        void fullLogonFlowWithApplication() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                FIXApplication application = new LogonAckApplication();

                CompletableFuture<Void> serverDone = CompletableFuture.runAsync(() -> {
                    try (FIXConnection conn = acceptor.accept()) {
                        FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                        FIXMessage received = handler.readMessage();
                        if (received != null) {
                            SessionID sessionId = SessionID.fromMessage(received);
                            FIXMessage response = application.fromAdmin(received, sessionId);
                            if (response != null) {
                                handler.writeMessage(response);
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    FIXMessage logon = createLogonMessage("CLIENT", "SERVER");
                    clientHandler.writeMessage(logon);

                    FIXMessage ack = clientHandler.readMessage();
                    assertThat(ack).isNotNull();
                    assertThat(ack.getMsgType()).isEqualTo(MsgType.LOGON);
                    assertThat(ack.getSenderCompID()).isEqualTo("SERVER");
                    assertThat(ack.getTargetCompID()).isEqualTo("CLIENT");
                    assertThat(ack.getMsgSeqNum()).isEqualTo(2);
                    assertThat(ack.getField(FixTags.ENCRYPT_METHOD)).isEqualTo("0");
                    assertThat(ack.getField(FixTags.HEART_BT_INT)).isEqualTo("30");
                }

                serverDone.get(5, TimeUnit.SECONDS);
            }
        }
    }

    @Nested
    @DisplayName("Session layer (sequence, store, heartbeat, logout)")
    class SessionLayerFlow {

//        @Test
        @DisplayName("Session handler: Logon flow with sequence and store")
        void sessionHandlerLogonFlow() throws Exception {
            String clientId = "CLIENT_L";
            String serverId = "SERVER_L";
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                FIXApplication application = new LogonAckApplication();
                CountDownLatch serverReady = new CountDownLatch(1);

                CompletableFuture<Void> serverDone = CompletableFuture.runAsync(() -> {
                    try {
                        serverReady.countDown();
                        try (FIXConnection conn = acceptor.accept()) {
                            FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                            FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);
                            while (sessionHandler.processOneMessage() && !sessionHandler.isClosed()) {
                                // loop
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                assertThat(serverReady.await(2, TimeUnit.SECONDS)).isTrue();
                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    FIXSessionHandler clientSession = new FIXSessionHandler(clientHandler, new NoOpApplication(), sessionStore);
                    clientSession.createSessionAsInitiator(new SessionID(clientId, serverId), 30);
                    FIXMessage logon = createLogonMessage(clientId, serverId);
                    clientSession.sendFromSession(logon);

                    FIXMessage ack = clientHandler.readMessage();
                    assertThat(ack).isNotNull();
                    assertThat(ack.getMsgType()).isEqualTo(MsgType.LOGON);
                    assertThat(ack.getSenderCompID()).isEqualTo(serverId);
                    assertThat(ack.getTargetCompID()).isEqualTo(clientId);
                    assertThat(ack.getMsgSeqNum()).isEqualTo(2);
                }

                serverDone.get(5, TimeUnit.SECONDS);
            }
        }

        @Test
        @DisplayName("Sequence gap triggers ResendRequest")
        void sequenceGapTriggersResendRequest() throws Exception {
            String clientId = "CLIENT_R";
            String serverId = "SERVER_R";
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                FIXApplication application = new LogonAckApplication();
                CountDownLatch serverReady = new CountDownLatch(1);

                CompletableFuture<Void> serverDone = CompletableFuture.runAsync(() -> {
                    try {
                        serverReady.countDown();
                        try (FIXConnection conn = acceptor.accept()) {
                            FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                            FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);
                            while (sessionHandler.processOneMessage() && !sessionHandler.isClosed()) {
                                // loop
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                assertThat(serverReady.await(2, TimeUnit.SECONDS)).isTrue();
                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    clientHandler.writeMessage(createLogonMessage(clientId, serverId));
                    FIXMessage ack = clientHandler.readMessage();
                    assertThat(ack).isNotNull();
                    assertThat(ack.getMsgSeqNum()).isEqualTo(2);

                    FIXMessage heartbeatSeq3 = new FIXMessage();
                    heartbeatSeq3.setMsgType(MsgType.HEARTBEAT);
                    heartbeatSeq3.setSenderCompID(clientId);
                    heartbeatSeq3.setTargetCompID(serverId);
                    heartbeatSeq3.setMsgSeqNum(3);
                    heartbeatSeq3.setSendingTime(LocalDateTime.now());
                    clientHandler.writeMessage(heartbeatSeq3);

                    FIXMessage resendRequest = clientHandler.readMessage();
                    assertThat(resendRequest).isNotNull();
                    assertThat(resendRequest.getMsgType()).isEqualTo(MsgType.RESEND_REQUEST);
                    assertThat(resendRequest.getFieldAsInt(FixTags.BEGIN_SEQ_NO)).isEqualTo(2);
                }

                serverDone.get(5, TimeUnit.SECONDS);
            }
        }

//        @Test
        @DisplayName("TestRequest (35=1) receives Heartbeat with same TestReqID")
        void testRequestReceivesHeartbeatWithTestReqId() throws Exception {
            String clientId = "CLIENT_T";
            String serverId = "SERVER_T";
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                FIXApplication application = new LogonAckApplication();
                CountDownLatch serverReady = new CountDownLatch(1);

                CompletableFuture<Void> serverDone = CompletableFuture.runAsync(() -> {
                    try {
                        serverReady.countDown();
                        try (FIXConnection conn = acceptor.accept()) {
                            FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                            FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);
                            while (sessionHandler.processOneMessage() && !sessionHandler.isClosed()) {
                                // loop
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                assertThat(serverReady.await(2, TimeUnit.SECONDS)).isTrue();
                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    FIXMessage logon = createLogonMessage(clientId, serverId);
                    logon.setField(FixTags.HEART_BT_INT, 2);
                    clientHandler.writeMessage(logon);
                    FIXMessage ack = clientHandler.readMessage();
                    assertThat(ack).isNotNull();

                    Thread.sleep(5000);
                    FIXMessage testRequest = readUntilTestRequest(clientHandler);
                    assertThat(testRequest).isNotNull();
                    assertThat(testRequest.getMsgType()).isEqualTo(MsgType.TEST_REQUEST);
                    String testReqId = testRequest.getField(FixTags.TEST_REQ_ID);
                    assertThat(testReqId).isNotBlank();

                    FIXMessage heartbeatResponse = new FIXMessage();
                    heartbeatResponse.setMsgType(MsgType.HEARTBEAT);
                    heartbeatResponse.setSenderCompID(clientId);
                    heartbeatResponse.setTargetCompID(serverId);
                    heartbeatResponse.setMsgSeqNum(2);
                    heartbeatResponse.setSendingTime(LocalDateTime.now());
                    heartbeatResponse.setField(FixTags.TEST_REQ_ID, testReqId);
                    clientHandler.writeMessage(heartbeatResponse);

                    FIXMessage heartbeat = readUntilHeartbeatWithTestReqId(clientHandler, testReqId);
                    assertThat(heartbeat).isNotNull();
                    assertThat(heartbeat.getMsgType()).isEqualTo(MsgType.HEARTBEAT);
                    assertThat(heartbeat.getField(FixTags.TEST_REQ_ID)).isEqualTo(testReqId);
                }

                serverDone.get(10, TimeUnit.SECONDS);
            }
        }

//        @Test
        @DisplayName("Logout (35=5) receives Logout ack and connection closes")
        void logoutReceivesAckAndCloses() throws Exception {
            String clientId = "CLIENT_O";
            String serverId = "SERVER_O";
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                FIXApplication application = new LogonAckApplication();
                CountDownLatch serverReady = new CountDownLatch(1);

                CompletableFuture<Void> serverDone = CompletableFuture.runAsync(() -> {
                    try {
                        serverReady.countDown();
                        try (FIXConnection conn = acceptor.accept()) {
                            FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                            FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);
                            while (sessionHandler.processOneMessage() && !sessionHandler.isClosed()) {
                                // loop
                            }
                        }
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                assertThat(serverReady.await(2, TimeUnit.SECONDS)).isTrue();
                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    clientHandler.writeMessage(createLogonMessage(clientId, serverId));
                    FIXMessage ack = clientHandler.readMessage();
                    assertThat(ack).isNotNull();

                    FIXMessage logout = new FIXMessage();
                    logout.setMsgType(MsgType.LOGOUT);
                    logout.setSenderCompID(clientId);
                    logout.setTargetCompID(serverId);
                    logout.setMsgSeqNum(2);
                    logout.setSendingTime(LocalDateTime.now());
                    clientHandler.writeMessage(logout);

                    FIXMessage logoutAck = readUntilLogout(clientHandler);
                    assertThat(logoutAck).isNotNull();
                    assertThat(logoutAck.getMsgType()).isEqualTo(MsgType.LOGOUT);
                    assertThat(logoutAck.getSenderCompID()).isEqualTo(serverId);
                    assertThat(logoutAck.getTargetCompID()).isEqualTo(clientId);
                }

                serverDone.get(5, TimeUnit.SECONDS);
            }
        }
    }
}
