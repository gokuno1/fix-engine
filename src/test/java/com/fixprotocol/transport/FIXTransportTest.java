package com.fixprotocol.transport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for TCP transport: {@link FIXAcceptor}, {@link FIXInitiator}, {@link FIXConnection}.
 */
@DisplayName("FIX Transport Tests")
class FIXTransportTest {

    @Nested
    @DisplayName("FIXAcceptor Tests")
    class FIXAcceptorTests {

        @Test
        @DisplayName("Should bind to port 0 and return valid local port")
        void shouldBindToPortZero() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                assertThat(port).isGreaterThan(0);
                assertThat(acceptor.getLocalSocketAddress()).isNotNull();
            }
        }

        @Test
        @DisplayName("Should accept connection from initiator")
        void shouldAcceptConnection() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();

                CompletableFuture<FIXConnection> serverConnection = CompletableFuture.supplyAsync(() -> {
                    try {
                        return acceptor.accept();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                FIXInitiator initiator = new FIXInitiator();
                try (FIXConnection clientConn = initiator.connect("127.0.0.1", port)) {
                    assertThat(clientConn.isClosed()).isFalse();
                }

                try (FIXConnection serverConn = serverConnection.get(2, TimeUnit.SECONDS)) {
                    assertThat(serverConn.isClosed()).isFalse();
                }
            }
        }

        @Test
        @DisplayName("Should close and stop accepting")
        void shouldClose() throws Exception {
            FIXAcceptor acceptor = new FIXAcceptor(0);
            acceptor.close();
            assertThat(acceptor.isClosed()).isTrue();
            assertThatThrownBy(acceptor::accept).isInstanceOf(java.io.IOException.class);
        }
    }

    @Nested
    @DisplayName("FIXInitiator Tests")
    class FIXInitiatorTests {

        @Test
        @DisplayName("Should connect to localhost")
        void shouldConnectToLocalhost() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                CompletableFuture.runAsync(() -> {
                    try {
                        try (FIXConnection c = acceptor.accept()) {
                            // just accept and close
                        }
                    } catch (Exception ignored) { }
                });

                FIXInitiator initiator = new FIXInitiator();
                try (FIXConnection conn = initiator.connect("127.0.0.1", port)) {
                    assertThat(conn.isClosed()).isFalse();
                }
            }
        }

        @Test
        @DisplayName("Should connect with timeout")
        void shouldConnectWithTimeout() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                CompletableFuture.runAsync(() -> {
                    try {
                        try (FIXConnection c = acceptor.accept()) { }
                    } catch (Exception ignored) { }
                });

                FIXInitiator initiator = new FIXInitiator();
                try (FIXConnection conn = initiator.connect("127.0.0.1", port, 5000)) {
                    assertThat(conn.isClosed()).isFalse();
                }
            }
        }
    }

    @Nested
    @DisplayName("FIXConnection Tests")
    class FIXConnectionTests {

        @Test
        @DisplayName("Should read bytes written by peer")
        void shouldReadBytesWrittenByPeer() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                byte[] payload = "8=FIX.4.4|9=5|35=A|10=123|".getBytes(StandardCharsets.US_ASCII);

                CompletableFuture<byte[]> serverRead = CompletableFuture.supplyAsync(() -> {
                    try (FIXConnection conn = acceptor.accept()) {
                        InputStream in = conn.getInputStream();
                        byte[] buf = new byte[payload.length];
                        int n = 0;
                        while (n < buf.length) {
                            int r = in.read(buf, n, buf.length - n);
                            if (r <= 0) break;
                            n += r;
                        }
                        return java.util.Arrays.copyOf(buf, n);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection client = new FIXInitiator().connect("127.0.0.1", port)) {
                    OutputStream out = client.getOutputStream();
                    out.write(payload);
                    out.flush();
                }

                byte[] received = serverRead.get(2, TimeUnit.SECONDS);
                assertThat(received).isEqualTo(payload);
            }
        }

        @Test
        @DisplayName("Should write and read both directions")
        void shouldWriteAndReadBothDirections() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                String clientToServer = "HELLO";
                String serverToClient = "WORLD";

                CompletableFuture<String> clientReceived = CompletableFuture.supplyAsync(() -> {
                    try (FIXConnection conn = new FIXInitiator().connect("127.0.0.1", port)) {
                        conn.getOutputStream().write(clientToServer.getBytes(StandardCharsets.US_ASCII));
                        conn.getOutputStream().flush();
                        byte[] buf = new byte[64];
                        int n = conn.getInputStream().read(buf);
                        return n > 0 ? new String(buf, 0, n, StandardCharsets.US_ASCII) : "";
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                try (FIXConnection server = acceptor.accept()) {
                    byte[] buf = new byte[64];
                    int n = server.getInputStream().read(buf);
                    assertThat(n).isGreaterThan(0);
                    assertThat(new String(buf, 0, n, StandardCharsets.US_ASCII)).isEqualTo(clientToServer);
                    server.getOutputStream().write(serverToClient.getBytes(StandardCharsets.US_ASCII));
                    server.getOutputStream().flush();
                }

                assertThat(clientReceived.get(2, TimeUnit.SECONDS)).isEqualTo(serverToClient);
            }
        }

        @Test
        @DisplayName("Close should make isClosed true")
        void closeShouldMakeIsClosedTrue() throws Exception {
            try (FIXAcceptor acceptor = new FIXAcceptor(0)) {
                int port = acceptor.getLocalPort();
                CompletableFuture<FIXConnection> serverConn = CompletableFuture.supplyAsync(() -> {
                    try {
                        return acceptor.accept();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

                FIXConnection client = new FIXInitiator().connect("127.0.0.1", port);
                assertThat(client.isClosed()).isFalse();
                client.close();
                assertThat(client.isClosed()).isTrue();

                try (FIXConnection s = serverConn.get(2, TimeUnit.SECONDS)) {
                    s.close();
                    assertThat(s.isClosed()).isTrue();
                }
            }
        }
    }
}
