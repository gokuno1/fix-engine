package com.fixprotocol.transport;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link FIXConnectionHandler}.
 */
@DisplayName("FIXConnectionHandler Tests")
class FIXConnectionHandlerTest {

    private static final char PIPE = '|';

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
    @DisplayName("TCP Round-Trip Tests")
    class TCPRoundTripTests {

        @Test
        @DisplayName("Client sends Logon, server reads and asserts")
        void clientSendsLogonServerReads() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();

                CompletableFuture<FIXMessage> serverReceived = CompletableFuture.supplyAsync(() -> {
                    try (FIXConnection conn = acceptor.accept()) {
                        FIXConnectionHandler h = new FIXConnectionHandler(conn, PIPE);
                        return h.readMessage();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler clientHandler = new FIXConnectionHandler(clientConn, PIPE);
                    FIXMessage logon = createLogonMessage("CLIENT", "SERVER");
                    clientHandler.writeMessage(logon);
                }

                FIXMessage received = serverReceived.get(5, TimeUnit.SECONDS);
                assertThat(received).isNotNull();
                assertThat(received.getMsgType()).isEqualTo(MsgType.LOGON);
                assertThat(received.getSenderCompID()).isEqualTo("CLIENT");
                assertThat(received.getTargetCompID()).isEqualTo("SERVER");
                assertThat(received.getMsgSeqNum()).isEqualTo(1);
                assertThat(received.getField(FixTags.ENCRYPT_METHOD)).isEqualTo("0");
                assertThat(received.getField(FixTags.HEART_BT_INT)).isEqualTo("30");
            }
        }

        @Test
        @DisplayName("Server sends Logon ack, client reads and asserts")
        void serverSendsLogonAckClientReads() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();

                CompletableFuture<FIXMessage> clientReceived = CompletableFuture.supplyAsync(() -> {
                    try (FIXConnection conn = new FIXInitiator().connect("127.0.0.1", port)) {
                        FIXConnectionHandler h = new FIXConnectionHandler(conn, PIPE);
                        FIXMessage logon = createLogonMessage("CLIENT", "SERVER");
                        h.writeMessage(logon);
                        return h.readMessage();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection serverConn = acceptor.accept()) {
                    FIXConnectionHandler serverHandler = new FIXConnectionHandler(serverConn, PIPE);
                    FIXMessage received = serverHandler.readMessage();
                    assertThat(received.getMsgType()).isEqualTo(MsgType.LOGON);

                    FIXMessage ack = createLogonMessage("SERVER", "CLIENT");
                    ack.setMsgSeqNum(2);
                    serverHandler.writeMessage(ack);
                }

                FIXMessage ack = clientReceived.get(5, TimeUnit.SECONDS);
                assertThat(ack).isNotNull();
                assertThat(ack.getMsgType()).isEqualTo(MsgType.LOGON);
                assertThat(ack.getSenderCompID()).isEqualTo("SERVER");
                assertThat(ack.getTargetCompID()).isEqualTo("CLIENT");
                assertThat(ack.getMsgSeqNum()).isEqualTo(2);
            }
        }

        @Test
        @DisplayName("Multiple messages: client sends two, server reads two")
        void multipleMessagesRoundTrip() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();

                CompletableFuture<int[]> serverCount = CompletableFuture.supplyAsync(() -> {
                    try (FIXConnection conn = acceptor.accept()) {
                        FIXConnectionHandler h = new FIXConnectionHandler(conn, PIPE);
                        FIXMessage first = h.readMessage();
                        FIXMessage second = h.readMessage();
                        return new int[]{
                            first != null ? 1 : 0,
                            second != null ? 1 : 0
                        };
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection clientConn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler h = new FIXConnectionHandler(clientConn, PIPE);
                    h.writeMessage(createLogonMessage("C", "S"));
                    h.writeMessage(createLogonMessage("C", "S"));
                }

                int[] counts = serverCount.get(5, TimeUnit.SECONDS);
                assertThat(counts[0]).isEqualTo(1);
                assertThat(counts[1]).isEqualTo(1);
            }
        }
    }

    @Nested
    @DisplayName("Handler Configuration Tests")
    class HandlerConfigurationTests {

        @Test
        @DisplayName("Should return underlying connection")
        void shouldReturnConnection() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                CompletableFuture.runAsync(() -> {
                    try {
                        try (FIXConnection c = acceptor.accept()) { }
                    } catch (Exception ignored) { }
                });
                try (FIXConnection conn = new FIXInitiator().connect("127.0.0.1", port)) {
                    FIXConnectionHandler handler = new FIXConnectionHandler(conn, PIPE);
                    assertThat(handler.getConnection()).isSameAs(conn);
                    assertThat(handler.getDelimiter()).isEqualTo(PIPE);
                }
            }
        }
    }
}
