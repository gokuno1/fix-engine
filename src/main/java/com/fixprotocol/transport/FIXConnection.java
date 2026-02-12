package com.fixprotocol.transport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Objects;

/**
 * Represents a single TCP connection for FIX message exchange.
 * <p>
 * Wraps a {@link Socket} and exposes its input and output streams. Used by both
 * {@link FIXAcceptor} (server side) and {@link FIXInitiator} (client side) so that
 * session and application layers do not depend on who initiated the connection.
 * </p>
 *
 * @since 1.0.0
 * @see FIXAcceptor
 * @see FIXInitiator
 */
@Slf4j
public class FIXConnection implements AutoCloseable {

    private final Socket socket;
    private volatile boolean closed;

    /**
     * Creates a connection wrapping the given socket.
     *
     * @param socket the TCP socket (must not be null)
     */
    public FIXConnection(Socket socket) {
        this.socket = Objects.requireNonNull(socket, "Socket cannot be null");
        this.closed = false;
    }

    /**
     * Returns the input stream for reading from the remote side.
     *
     * @return the socket input stream
     * @throws IOException if the stream cannot be obtained or the connection is closed
     */
    public InputStream getInputStream() throws IOException {
        ensureOpen();
        return socket.getInputStream();
    }

    /**
     * Returns the output stream for writing to the remote side.
     *
     * @return the socket output stream
     * @throws IOException if the stream cannot be obtained or the connection is closed
     */
    public OutputStream getOutputStream() throws IOException {
        ensureOpen();
        return socket.getOutputStream();
    }

    /**
     * Returns whether this connection is closed.
     *
     * @return true if {@link #close()} has been called or the socket is closed
     */
    public boolean isClosed() {
        return closed || socket.isClosed();
    }

    /**
     * Closes this connection and the underlying socket.
     */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            socket.close();
        } catch (IOException e) {
            log.warn("Error closing socket: {}", e.getMessage());
        }
    }

    private void ensureOpen() throws IOException {
        if (isClosed()) {
            throw new IOException("Connection is closed");
        }
    }
}
