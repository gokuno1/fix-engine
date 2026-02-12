package com.fixprotocol.transport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.util.Objects;

/**
 * Server that accepts incoming FIX TCP connections.
 * <p>
 * Binds to a port (or a system-chosen port when 0 is used) and blocks on
 * {@link #accept()} until a client connects. Returns a {@link FIXConnection}
 * for each accepted connection.
 * </p>
 *
 * @since 1.0.0
 * @see FIXInitiator
 * @see FIXConnection
 */
@Slf4j
public class FIXAcceptor implements AutoCloseable {

    private final ServerSocket serverSocket;
    private volatile boolean closed;

    /**
     * Creates an acceptor that listens on the given port.
     *
     * @param port the port to bind to (0 for a system-chosen free port)
     * @throws IOException if the server socket cannot be created or bound
     */
    public FIXAcceptor(int port) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.closed = false;
        log.debug("FIXAcceptor bound to port {}", getLocalPort());
    }

    /**
     * Returns the local port this acceptor is listening on.
     *
     * @return the port number
     */
    public int getLocalPort() {
        return serverSocket.getLocalPort();
    }

    /**
     * Returns the local address (host:port) of this acceptor.
     *
     * @return the local socket address, or null if not bound
     */
    public SocketAddress getLocalSocketAddress() {
        return serverSocket.getLocalSocketAddress();
    }

    /**
     * Blocks until one client connects, then returns a {@link FIXConnection} for that client.
     *
     * @return a new connection to the client
     * @throws IOException if accept fails or the acceptor is closed
     */
    public FIXConnection accept() throws IOException {
        if (closed) {
            throw new IOException("Acceptor is closed");
        }
        Socket socket = serverSocket.accept();
        log.debug("Accepted connection from {}", socket.getRemoteSocketAddress());
        return new FIXConnection(socket);
    }

    /**
     * Closes the acceptor and stops accepting new connections. Existing connections
     * are not closed.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            serverSocket.close();
        } catch (IOException e) {
            log.warn("Error closing acceptor: {}", e.getMessage());
        }
    }

    /**
     * Returns whether this acceptor has been closed.
     *
     * @return true if {@link #close()} has been called
     */
    public boolean isClosed() {
        return closed || serverSocket.isClosed();
    }
}
