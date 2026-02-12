package com.fixprotocol.parser;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Extracts complete FIX messages from a stream of bytes.
 * <p>
 * Delegates message-boundary logic to {@link FIXParser#computeMessageLength(String)} so that
 * header/body/trailer rules and any future format changes are defined in one place.
 * </p>
 * <p>
 * Supports both SOH ({@code \u0001}) and pipe ({@code |}) delimiters, detected by the parser.
 * </p>
 *
 * <h2>Usage Example</h2>
 * <pre>{@code
 * MessageFramer framer = new MessageFramer();
 * try (InputStream in = socket.getInputStream()) {
 *     String rawMessage = framer.readMessage(in);
 *     if (rawMessage != null) {
 *         FIXMessage message = parser.parse(rawMessage);
 *         // ...
 *     }
 * }
 * }</pre>
 *
 * @since 1.0.0
 * @see FIXParser
 * @see FIXParser#computeMessageLength(String)
 * @see FIXBuilder
 */
@Slf4j
public class MessageFramer {

    /** SOH (Start of Header) - standard FIX delimiter. */
    public static final char SOH = '\u0001';

    /** Pipe - alternative delimiter for testing. */
    public static final char PIPE = '|';

    /** Minimum bytes to attempt message length computation (e.g. "8=FIX.4.4|9="). */
    private static final int MIN_HEADER_BYTES = 12;

    /** Initial buffer size. */
    private static final int INITIAL_BUFFER_SIZE = 4096;

    private byte[] buffer;
    private int length;

    public MessageFramer() {
        this.buffer = new byte[INITIAL_BUFFER_SIZE];
        this.length = 0;
    }

    /**
     * Reads from the stream until one complete FIX message is available, then returns
     * it as a string and removes it from the internal buffer. Any remaining bytes
     * are kept for the next call.
     *
     * @param input the stream to read from (e.g. socket input stream)
     * @return one complete FIX message string (US-ASCII), or null if the stream
     *         ended and no complete message was available
     * @throws IOException if an I/O error occurs
     * @throws FIXParseException if the stream does not start with a valid FIX header
     *         or body length is invalid
     */
    public String readMessage(InputStream input) throws IOException {
        while (true) {
            if (length < MIN_HEADER_BYTES) {
                int n = input.read(buffer, length, buffer.length - length);
                if (n <= 0) {
                    if (length > 0) {
                        throw new FIXParseException(
                            "Stream ended with incomplete message: only " + length + " bytes",
                            new String(buffer, 0, length, StandardCharsets.US_ASCII));
                    }
                    return null;
                }
                length += n;
                continue;
            }

            if (buffer[0] != '8' || buffer[1] != '=') {
                throw new FIXParseException(
                    "FIX message must start with 8=; got invalid prefix",
                    new String(buffer, 0, Math.min(length, 20), StandardCharsets.US_ASCII));
            }

            String prefix = new String(buffer, 0, length, StandardCharsets.US_ASCII);
            int messageLength;
            try {
                messageLength = FIXParser.computeMessageLength(prefix);
            } catch (FIXParseException e) {
                throw e;
            }
            if (messageLength < 0) {
                ensureCapacity(length + 64);
                int n = input.read(buffer, length, buffer.length - length);
                if (n <= 0) {
                    throw new FIXParseException("Stream ended before complete header",
                        new String(buffer, 0, length, StandardCharsets.US_ASCII));
                }
                length += n;
                continue;
            }

            if (length < messageLength) {
                ensureCapacity(messageLength);
                int n = input.read(buffer, length, buffer.length - length);
                if (n <= 0) {
                    throw new FIXParseException(
                        "Stream ended with incomplete message: need " + messageLength + ", have " + length,
                        new String(buffer, 0, length, StandardCharsets.US_ASCII));
                }
                length += n;
                continue;
            }

            // Include trailing delimiter if computed length excluded it (FIX messages end with delim)
            String message = new String(buffer, 0, messageLength, StandardCharsets.US_ASCII);
            if (!endsWithDelimiter(message) && length > messageLength) {
                messageLength++;
                message = new String(buffer, 0, messageLength, StandardCharsets.US_ASCII);
            }
            log.debug("Framed message: length={}", messageLength);

            int remainder = length - messageLength;
            if (remainder > 0) {
                System.arraycopy(buffer, messageLength, buffer, 0, remainder);
                length = remainder;
                skipLeadingDelimiters();
            } else {
                length = 0;
            }
            return message;
        }
    }

    /**
     * Appends bytes to the internal buffer (e.g. for testing or when reading from a different source).
     * After appending, call {@link #tryExtractMessage()} to get a complete message if one is available.
     *
     * @param bytes bytes to append
     * @param offset start index in bytes
     * @param count  number of bytes to append
     */
    public void append(byte[] bytes, int offset, int count) {
        ensureCapacity(length + count);
        System.arraycopy(bytes, offset, buffer, length, count);
        length += count;
    }

    /**
     * If the internal buffer contains at least one complete FIX message, extracts and returns it
     * and removes it from the buffer. Otherwise returns null. Does not read from any stream.
     *
     * @return one complete FIX message string, or null if no complete message is available
     * @throws FIXParseException if the buffer starts with an invalid header or body length
     */
    public String tryExtractMessage() {
        if (length < MIN_HEADER_BYTES) {
            return null;
        }
        if (buffer[0] != '8' || buffer[1] != '=') {
            throw new FIXParseException("FIX message must start with 8=",
                new String(buffer, 0, Math.min(length, 20), StandardCharsets.US_ASCII));
        }

        String prefix = new String(buffer, 0, length, StandardCharsets.US_ASCII);
        int messageLength = FIXParser.computeMessageLength(prefix);
        if (messageLength < 0 || length < messageLength) {
            return null;
        }

        String message = new String(buffer, 0, messageLength, StandardCharsets.US_ASCII);
        if (!endsWithDelimiter(message) && length > messageLength) {
            messageLength++;
            message = new String(buffer, 0, messageLength, StandardCharsets.US_ASCII);
        }
        int remainder = length - messageLength;
        if (remainder > 0) {
            System.arraycopy(buffer, messageLength, buffer, 0, remainder);
            length = remainder;
            skipLeadingDelimiters();
        } else {
            length = 0;
        }
        return message;
    }

    private static boolean endsWithDelimiter(String s) {
        return s != null && s.length() > 0
            && (s.charAt(s.length() - 1) == SOH || s.charAt(s.length() - 1) == PIPE);
    }

    /** Skips leading SOH or PIPE bytes so the buffer starts with "8=" (next FIX message). */
    private void skipLeadingDelimiters() {
        while (length > 0 && (buffer[0] == (byte) SOH || buffer[0] == (byte) PIPE)) {
            System.arraycopy(buffer, 1, buffer, 0, length - 1);
            length--;
        }
    }

    /** Returns the number of bytes currently in the buffer (for testing). */
    public int getBufferedByteCount() {
        return length;
    }

    private void ensureCapacity(int required) {
        if (buffer.length >= required) return;
        int newCapacity = Math.max(buffer.length * 2, required);
        byte[] newBuffer = new byte[newCapacity];
        System.arraycopy(buffer, 0, newBuffer, 0, length);
        this.buffer = newBuffer;
    }
}
