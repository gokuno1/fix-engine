package com.fixprotocol.examples;

import com.fixprotocol.application.FIXApplication;
import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.parser.FIXParseException;
import com.fixprotocol.session.SessionID;
import com.fixprotocol.session.store.InMemorySessionStore;
import com.fixprotocol.session.store.SessionStore;
import com.fixprotocol.transport.FIXConnection;
import com.fixprotocol.transport.FIXConnectionHandler;
import com.fixprotocol.transport.FIXInitiator;
import com.fixprotocol.transport.FIXSessionHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.time.LocalDateTime;

/**
 * Minimal FIX client for demonstration: connects to a SimpleServer, sends Logon,
 * then runs the session layer so heartbeats and Test Request/response are handled.
 * Optionally runs for a few seconds to show heartbeat traffic, then sends Logout.
 * <p>
 * Run with: {@code mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleClient" -Dexec.args="localhost 9876"}
 * Default: {@code localhost 9876}. Optional third argument: run duration in seconds (default 10).
 */
@Slf4j
public final class SimpleClient {

    private static final char DELIMITER = '|';
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 9876;
    private static final int DEFAULT_RUN_SECONDS = 10;
    private static final String CLIENT_ID = "DEMO_CLIENT";
    private static final String SERVER_ID = "DEMO_SERVER";
    private static final int HEART_BT_INT = 30;

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? parsePort(args[1]) : DEFAULT_PORT;
        int runSeconds = args.length > 2 ? parseRunSeconds(args[2]) : DEFAULT_RUN_SECONDS;

        log.info("Connecting to {}:{} (run for {}s, HeartBtInt={})", host, port, runSeconds, HEART_BT_INT);

        SessionStore sessionStore = new InMemorySessionStore();
        FIXApplication application = (message, sessionId) -> null; // no admin response from client

        try (FIXConnection conn = new FIXInitiator().connect(host, port, 5000)) {
            log.info("Connected to server.");

            FIXConnectionHandler handler = new FIXConnectionHandler(conn, DELIMITER);
            FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);

            sessionHandler.createSessionAsInitiator(new SessionID(CLIENT_ID, SERVER_ID), HEART_BT_INT);
            FIXMessage logon = createLogon(CLIENT_ID, SERVER_ID);
            sessionHandler.sendFromSession(logon);
            log.info("Logon sent. Waiting for Logon ack...");

            // Read loop: process incoming (Logon ack, heartbeats, Test Request response, etc.)
            long deadline = System.currentTimeMillis() + runSeconds * 1000L;
            while (System.currentTimeMillis() < deadline && !sessionHandler.isClosed()) {
                if (!sessionHandler.processOneMessage()) {
                    break;
                }
            }

            if (!sessionHandler.isClosed() && !sessionHandler.isLoggedOut()) {
                log.info("Sending Logout after {}s demo run.", runSeconds);
                sessionHandler.sendLogoutAndClose("Demo finished");
            } else {
                log.info("Session already closed or logged out.");
            }
        } catch (IOException e) {
            log.error("Client I/O error: {}", e.getMessage());
        } catch (FIXParseException e) {
            log.error("Parse error: {}", e.getMessage());
        }
    }

    private static FIXMessage createLogon(String sender, String target) {
        FIXMessage m = new FIXMessage();
        m.setMsgType(MsgType.LOGON);
        m.setSenderCompID(sender);
        m.setTargetCompID(target);
        m.setMsgSeqNum(1);
        m.setSendingTime(LocalDateTime.now());
        m.setField(FixTags.ENCRYPT_METHOD, 0);
        m.setField(FixTags.HEART_BT_INT, HEART_BT_INT);
        return m;
    }

    private static int parsePort(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            log.warn("Invalid port '{}', using default {}", s, DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }

    private static int parseRunSeconds(String s) {
        try {
            return Math.max(1, Integer.parseInt(s));
        } catch (NumberFormatException e) {
            log.warn("Invalid run seconds '{}', using default {}", s, DEFAULT_RUN_SECONDS);
            return DEFAULT_RUN_SECONDS;
        }
    }
}
