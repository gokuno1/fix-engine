package com.fixprotocol.transport;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Objects;

/**
 * Client that initiates FIX TCP connections to a remote acceptor.
 * <p>
 * Connects to a given host and port and returns a {@link FIXConnection} for
 * sending and receiving FIX messages.
 * </p>
 *
 * @since 1.0.0
 * @see FIXAcceptor
 * @see FIXConnection
 */
@Slf4j
public class FIXInitiator {

    /**
     * Connects to the given host and port and returns a connection.
     *
     * @param host the remote host name or IP address
     * @param port the remote port
     * @return a new connection to the server
     * @throws IOException if the connection cannot be established
     */
    public FIXConnection connect(String host, int port) throws IOException {
        Objects.requireNonNull(host, "Host cannot be null");
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port));
        log.debug("Connected to {}:{}", host, port);
        return new FIXConnection(socket);
    }

    /**
     * Connects to the given host and port with a timeout.
     *
     * @param host    the remote host name or IP address
     * @param port    the remote port
     * @param timeoutMs connection timeout in milliseconds
     * @return a new connection to the server
     * @throws IOException if the connection cannot be established within the timeout
     */
    public FIXConnection connect(String host, int port, int timeoutMs) throws IOException {
        Objects.requireNonNull(host, "Host cannot be null");
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(host, port), timeoutMs);
        log.debug("Connected to {}:{}", host, port);
        return new FIXConnection(socket);
    }
}
