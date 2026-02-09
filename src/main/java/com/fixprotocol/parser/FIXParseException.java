package com.fixprotocol.parser;

/**
 * Exception thrown when FIX message parsing fails.
 * 
 * <p>This exception is thrown by {@link FIXParser} when a message cannot be parsed
 * due to structural issues, validation failures, or malformed content.</p>
 * 
 * <h2>Common Causes</h2>
 * <ul>
 *   <li>Invalid checksum</li>
 *   <li>Invalid body length</li>
 *   <li>Missing required header fields (BeginString, BodyLength, MsgType)</li>
 *   <li>Missing checksum (Tag 10)</li>
 *   <li>Malformed field format (missing '=' separator)</li>
 *   <li>Invalid tag number (not numeric)</li>
 * </ul>
 * 
 * @since 1.0.0
 */
public class FIXParseException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The tag number that caused the error, if applicable */
    private final Integer tag;

    /** The raw message that failed to parse, if available */
    private final String rawMessage;

    /**
     * Creates a new parse exception with a message.
     * 
     * @param message the error message
     */
    public FIXParseException(String message) {
        super(message);
        this.tag = null;
        this.rawMessage = null;
    }

    /**
     * Creates a new parse exception with a message and cause.
     * 
     * @param message the error message
     * @param cause the underlying cause
     */
    public FIXParseException(String message, Throwable cause) {
        super(message, cause);
        this.tag = null;
        this.rawMessage = null;
    }

    /**
     * Creates a new parse exception with tag information.
     * 
     * @param message the error message
     * @param tag the tag number that caused the error
     */
    public FIXParseException(String message, int tag) {
        super(message + " [Tag=" + tag + "]");
        this.tag = tag;
        this.rawMessage = null;
    }

    /**
     * Creates a new parse exception with tag and raw message information.
     * 
     * @param message the error message
     * @param tag the tag number that caused the error
     * @param rawMessage the raw message that failed to parse
     */
    public FIXParseException(String message, int tag, String rawMessage) {
        super(message + " [Tag=" + tag + "]");
        this.tag = tag;
        this.rawMessage = rawMessage;
    }

    /**
     * Creates a new parse exception with raw message information.
     * 
     * @param message the error message
     * @param rawMessage the raw message that failed to parse
     */
    public FIXParseException(String message, String rawMessage) {
        super(message);
        this.tag = null;
        this.rawMessage = rawMessage;
    }

    /**
     * Gets the tag number that caused the error.
     * 
     * @return the tag number, or null if not applicable
     */
    public Integer getTag() {
        return tag;
    }

    /**
     * Gets the raw message that failed to parse.
     * 
     * @return the raw message, or null if not available
     */
    public String getRawMessage() {
        return rawMessage;
    }

    /**
     * Checks if this exception is related to a specific tag.
     * 
     * @return true if a tag number is available
     */
    public boolean hasTag() {
        return tag != null;
    }
}
