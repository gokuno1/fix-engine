package com.fixprotocol.examples;

import com.fixprotocol.application.FIXApplication;
import com.fixprotocol.application.LogonAckApplication;
import com.fixprotocol.parser.FIXParseException;
import com.fixprotocol.session.store.InMemorySessionStore;
import com.fixprotocol.session.store.SessionStore;
import com.fixprotocol.transport.FIXAcceptor;
import com.fixprotocol.transport.FIXConnection;
import com.fixprotocol.transport.FIXConnectionHandler;
import com.fixprotocol.transport.FIXSessionHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

/**
 * Minimal FIX server for demonstration: listens on a port, accepts one connection,
 * and runs the session layer (Logon, heartbeats, Test Request, Logout) in a loop.
 * <p>
 * Run with: {@code mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer"}
 * Or with a custom port: {@code mvn exec:java -Dexec.mainClass="com.fixprotocol.examples.SimpleServer" -Dexec.args="9999"}
 */
@Slf4j
public final class SimpleServer {

    private static final char DELIMITER = '|';
    private static final int DEFAULT_PORT = 9876;

    public static void main(String[] args) {
        int port = args.length > 0 ? parsePort(args[0]) : DEFAULT_PORT;
        log.info("Starting FIX server on port {} (delimiter={}). Waiting for one connection...", port, DELIMITER);

        SessionStore sessionStore = new InMemorySessionStore();
        FIXApplication application = new LogonAckApplication();

        try (FIXAcceptor acceptor = new FIXAcceptor(port)) {
            FIXConnection conn = acceptor.accept();
            log.info("Client connected.");

            try (conn) {
                FIXConnectionHandler handler = new FIXConnectionHandler(conn, DELIMITER);
                FIXSessionHandler sessionHandler = new FIXSessionHandler(handler, application, sessionStore);

                while (sessionHandler.processOneMessage() && !sessionHandler.isClosed()) {
                    // process messages until Logout or I/O error
                }

                log.info("Session ended. Connection closed.");
            } catch (FIXParseException e) {
                log.error("Parse error: {}", e.getMessage());
            }
        } catch (IOException e) {
            log.error("Server I/O error: {}", e.getMessage());
        }
    }

    private static int parsePort(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            log.warn("Invalid port '{}', using default {}", s, DEFAULT_PORT);
            return DEFAULT_PORT;
        }
    }
}
