package com.fixprotocol.transport;

import com.fixprotocol.core.FIXMessage;
import com.fixprotocol.parser.FIXBuilder;
import com.fixprotocol.parser.FIXParseException;
import com.fixprotocol.parser.FIXParser;
import com.fixprotocol.parser.MessageFramer;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * Handles FIX message read/write over a {@link FIXConnection}.
 * <p>
 * Composes {@link MessageFramer}, {@link FIXParser}, and {@link FIXBuilder} so that
 * callers work with {@link FIXMessage} objects while the handler deals with framing,
 * parsing, and serialization over the connection's streams.
 * </p>
 * <p>
 * Use the same delimiter on both sides of a connection (SOH for production, pipe for tests).
 * </p>
 *
 * @since 1.0.0
 * @see FIXConnection
 * @see MessageFramer
 * @see FIXParser
 * @see FIXBuilder
 */
@Slf4j
@Getter
public class FIXConnectionHandler {

    private final FIXConnection connection;
    private final char delimiter;
    private final MessageFramer framer;
    private final FIXParser parser;
    private final FIXBuilder builder;

    /**
     * Creates a handler with SOH delimiter and validation enabled (production-style).
     *
     * @param connection the TCP connection (must not be null)
     */
    public FIXConnectionHandler(FIXConnection connection) {
        this(connection, MessageFramer.SOH);
    }

    /**
     * Creates a handler with the given delimiter (e.g. {@link MessageFramer#PIPE} for tests).
     *
     * @param connection the TCP connection (must not be null)
     * @param delimiter  field delimiter (SOH or PIPE)
     */
    public FIXConnectionHandler(FIXConnection connection, char delimiter) {
        this.connection = Objects.requireNonNull(connection, "Connection cannot be null");
        this.delimiter = delimiter;
        this.framer = new MessageFramer();
        this.parser = new FIXParser(true);
        this.builder = new FIXBuilder("FIX.4.4");
    }

    /**
     * Reads one FIX message from the connection (blocking).
     *
     * @return the next parsed message, or null if the stream ended and no message was available
     * @throws IOException       if an I/O error occurs
     * @throws FIXParseException if the stream contains invalid FIX data
     */
    public FIXMessage readMessage() throws IOException {
        InputStream in = connection.getInputStream();
        String raw = framer.readMessage(in);
        if (raw == null) {
            return null;
        }
        return parser.parse(raw);
    }

    /**
     * Builds a raw FIX message string without writing. Used when the exact raw must be
     * persisted before send (e.g. outbound message store) or when sending a modified replay.
     *
     * @param message the message to build (must not be null)
     * @return the raw FIX string
     * @throws IllegalArgumentException if the message is invalid for building
     */
    public String buildRaw(FIXMessage message) {
        Objects.requireNonNull(message, "Message cannot be null");
        return builder.build(message, delimiter);
    }

    /**
     * Writes one FIX message to the connection.
     *
     * @param message the message to send (must not be null)
     * @throws IOException              if an I/O error occurs
     * @throws IllegalArgumentException if the message is invalid for building
     */
    public void writeMessage(FIXMessage message) throws IOException {
        Objects.requireNonNull(message, "Message cannot be null");
        String raw = builder.build(message, delimiter);
        writeRaw(raw);
        log.debug("Sent FIX message: type={}, length={}", message.getMsgType(), raw.getBytes(StandardCharsets.US_ASCII).length);
    }

    /**
     * Writes a pre-built raw FIX message to the connection. Used for replay (resend) so
     * the exact bytes are sent without rebuilding from a message object.
     *
     * @param raw the raw FIX message string (must not be null)
     * @throws IOException if an I/O error occurs
     */
    public void writeRaw(String raw) throws IOException {
        Objects.requireNonNull(raw, "Raw message cannot be null");
        byte[] bytes = raw.getBytes(StandardCharsets.US_ASCII);
        OutputStream out = connection.getOutputStream();
        out.write(bytes);
        out.flush();
        log.debug("Sent raw FIX message: length={}", bytes.length);
    }
}
