package com.fixprotocol.parser;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.core.FIXMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Builder for converting {@link FIXMessage} objects into raw FIX message strings.
 * 
 * <p>This builder creates properly formatted FIX messages with correct body length
 * and checksum calculations.</p>
 * 
 * <h2>Message Structure</h2>
 * <pre>
 * Header:  8=FIX.4.4|9=BODY_LENGTH|35=MSGTYPE|49=SENDER|56=TARGET|34=SEQNUM|52=TIME|
 * Body:    (other fields in order)
 * Trailer: 10=CHECKSUM|
 * </pre>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * FIXBuilder builder = new FIXBuilder("FIX.4.4");
 * 
 * FIXMessage message = new FIXMessage();
 * message.setMsgType(MsgType.LOGON);
 * message.setSenderCompID("CLIENT");
 * message.setTargetCompID("SERVER");
 * message.setMsgSeqNum(1);
 * message.setSendingTime(LocalDateTime.now());
 * message.setField(FixTags.ENCRYPT_METHOD, 0);
 * message.setField(FixTags.HEART_BT_INT, 30);
 * 
 * // Build with SOH delimiter (production)
 * String rawMessage = builder.build(message);
 * 
 * // Build with pipe delimiter (testing/debugging)
 * String testMessage = builder.build(message, '|');
 * }</pre>
 * 
 * @since 1.0.0
 * @see FIXMessage
 * @see FIXParser
 */
public class FIXBuilder {

    private static final Logger logger = LoggerFactory.getLogger(FIXBuilder.class);

    /** SOH (Start of Header) character - standard FIX delimiter */
    public static final char SOH = '\u0001';

    /** Pipe character - alternative delimiter for testing */
    public static final char PIPE = '|';

    /** Default FIX version */
    private final String defaultVersion;

    /**
     * Creates a builder with the default FIX version "FIX.4.4".
     */
    public FIXBuilder() {
        this("FIX.4.4");
    }

    /**
     * Creates a builder with a specified FIX version.
     * 
     * @param defaultVersion the default FIX version (e.g., "FIX.4.4")
     */
    public FIXBuilder(String defaultVersion) {
        this.defaultVersion = defaultVersion;
    }

    /**
     * Builds a raw FIX message string using SOH delimiter.
     * 
     * @param message the FIXMessage to convert
     * @return the raw FIX message string
     * @throws IllegalArgumentException if required fields are missing
     */
    public String build(FIXMessage message) {
        return build(message, SOH);
    }

    /**
     * Builds a raw FIX message string using the specified delimiter.
     * 
     * @param message the FIXMessage to convert
     * @param delimiter the field delimiter to use
     * @return the raw FIX message string
     * @throws IllegalArgumentException if required fields are missing
     */
    public String build(FIXMessage message, char delimiter) {
        if (message == null) {
            throw new IllegalArgumentException("Message cannot be null");
        }

        logger.debug("Building FIX message with {} fields", message.getFieldCount());

        // Ensure BeginString is set
        String beginString = message.getBeginString();
        if (beginString == null || beginString.isEmpty()) {
            beginString = defaultVersion;
        }

        // Validate required fields
        validateRequiredFields(message);

        // Build the body (everything except 8, 9, 10)
        String body = buildBody(message, delimiter);

        // Build the header (8 and 9)
        String header = buildHeader(beginString, body.length(), delimiter);

        // Combine header and body
        String headerAndBody = header + body;

        // Calculate and append checksum
        String checksum = ChecksumCalculator.calculate(headerAndBody);
        String trailer = buildTrailer(checksum, delimiter);

        String result = headerAndBody + trailer;
        
        logger.debug("Built message: length={}, checksum={}", result.length(), checksum);
        
        return result;
    }

    /**
     * Builds a raw FIX message string without calculating checksum or body length.
     * Useful when these values are already set in the message.
     * 
     * @param message the FIXMessage to convert
     * @param delimiter the field delimiter to use
     * @return the raw FIX message string
     */
    public String buildRaw(FIXMessage message, char delimiter) {
        if (message == null) {
            throw new IllegalArgumentException("Message cannot be null");
        }

        StringBuilder sb = new StringBuilder();
        
        // Append fields in order: header fields first, then body, then trailer
        appendHeaderFields(sb, message, delimiter);
        appendBodyFields(sb, message, delimiter);
        appendTrailerFields(sb, message, delimiter);

        return sb.toString();
    }

    /**
     * Builds a human-readable version of the message for logging/debugging.
     * Uses pipe delimiter and includes field names.
     * 
     * @param message the FIXMessage to format
     * @return human-readable message string
     */
    public String buildReadable(FIXMessage message) {
        if (message == null) {
            return "null";
        }

        StringBuilder sb = new StringBuilder();
        Map<Integer, String> fields = message.getAllFields();
        
        for (Map.Entry<Integer, String> entry : fields.entrySet()) {
            int tag = entry.getKey();
            String value = entry.getValue();
            String tagName = FixTags.getTagName(tag);
            
            if (sb.length() > 0) {
                sb.append(PIPE);
            }
            sb.append(tag).append("(").append(tagName).append(")=").append(value);
        }
        
        return sb.toString();
    }

    // ========================================================================
    // PRIVATE HELPER METHODS
    // ========================================================================

    /**
     * Validates that required fields are present.
     * 
     * @param message the message to validate
     * @throws IllegalArgumentException if required fields are missing
     */
    private void validateRequiredFields(FIXMessage message) {
        if (!message.hasField(FixTags.MSG_TYPE)) {
            throw new IllegalArgumentException("Missing required field: MsgType (Tag 35)");
        }
        if (!message.hasField(FixTags.SENDER_COMP_ID)) {
            throw new IllegalArgumentException("Missing required field: SenderCompID (Tag 49)");
        }
        if (!message.hasField(FixTags.TARGET_COMP_ID)) {
            throw new IllegalArgumentException("Missing required field: TargetCompID (Tag 56)");
        }
        if (!message.hasField(FixTags.MSG_SEQ_NUM)) {
            throw new IllegalArgumentException("Missing required field: MsgSeqNum (Tag 34)");
        }
        if (!message.hasField(FixTags.SENDING_TIME)) {
            throw new IllegalArgumentException("Missing required field: SendingTime (Tag 52)");
        }
    }

    /**
     * Builds the message header (Tags 8 and 9).
     * 
     * @param beginString the FIX version
     * @param bodyLength the body length
     * @param delimiter the delimiter
     * @return the header string
     */
    private String buildHeader(String beginString, int bodyLength, char delimiter) {
        StringBuilder sb = new StringBuilder();
        
        // Tag 8 - BeginString (must be first)
        sb.append("8=").append(beginString).append(delimiter);
        
        // Tag 9 - BodyLength (must be second)
        sb.append("9=").append(bodyLength).append(delimiter);
        
        return sb.toString();
    }

    /**
     * Builds the message body (everything except Tags 8, 9, 10).
     * 
     * @param message the message
     * @param delimiter the delimiter
     * @return the body string
     */
    private String buildBody(FIXMessage message, char delimiter) {
        StringBuilder sb = new StringBuilder();
        
        // Tag 35 - MsgType (must be first in body)
        String msgType = message.getMsgType();
        sb.append("35=").append(msgType).append(delimiter);
        
        // Other header fields in standard order
        appendIfPresent(sb, message, FixTags.SENDER_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.TARGET_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.ON_BEHALF_OF_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.DELIVER_TO_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.SENDER_SUB_ID, delimiter);
        appendIfPresent(sb, message, FixTags.TARGET_SUB_ID, delimiter);
        appendIfPresent(sb, message, FixTags.SENDER_LOCATION_ID, delimiter);
        appendIfPresent(sb, message, FixTags.TARGET_LOCATION_ID, delimiter);
        appendIfPresent(sb, message, FixTags.MSG_SEQ_NUM, delimiter);
        appendIfPresent(sb, message, FixTags.POSS_DUP_FLAG, delimiter);
        appendIfPresent(sb, message, FixTags.POSS_RESEND, delimiter);
        appendIfPresent(sb, message, FixTags.SENDING_TIME, delimiter);
        appendIfPresent(sb, message, FixTags.ORIG_SENDING_TIME, delimiter);
        
        // Remaining body fields (non-header, non-trailer)
        Map<Integer, String> allFields = message.getAllFields();
        for (Map.Entry<Integer, String> entry : allFields.entrySet()) {
            int tag = entry.getKey();
            
            // Skip header fields (already added), skip 8/9/10
            if (isHeaderFieldAlreadyAdded(tag) || tag == FixTags.BEGIN_STRING 
                || tag == FixTags.BODY_LENGTH || tag == FixTags.CHECKSUM) {
                continue;
            }
            
            sb.append(tag).append("=").append(entry.getValue()).append(delimiter);
        }
        
        return sb.toString();
    }

    /**
     * Builds the message trailer (Tag 10).
     * 
     * @param checksum the checksum value
     * @param delimiter the delimiter
     * @return the trailer string
     */
    private String buildTrailer(String checksum, char delimiter) {
        return "10=" + checksum + delimiter;
    }

    /**
     * Appends a field if present.
     * 
     * @param sb the string builder
     * @param message the message
     * @param tag the tag
     * @param delimiter the delimiter
     */
    private void appendIfPresent(StringBuilder sb, FIXMessage message, int tag, char delimiter) {
        String value = message.getField(tag);
        if (value != null) {
            sb.append(tag).append("=").append(value).append(delimiter);
        }
    }

    /**
     * Checks if a header field was already added in buildBody.
     * 
     * @param tag the tag to check
     * @return true if the field was already added
     */
    private boolean isHeaderFieldAlreadyAdded(int tag) {
        return tag == FixTags.MSG_TYPE
            || tag == FixTags.SENDER_COMP_ID
            || tag == FixTags.TARGET_COMP_ID
            || tag == FixTags.ON_BEHALF_OF_COMP_ID
            || tag == FixTags.DELIVER_TO_COMP_ID
            || tag == FixTags.SENDER_SUB_ID
            || tag == FixTags.TARGET_SUB_ID
            || tag == FixTags.SENDER_LOCATION_ID
            || tag == FixTags.TARGET_LOCATION_ID
            || tag == FixTags.MSG_SEQ_NUM
            || tag == FixTags.POSS_DUP_FLAG
            || tag == FixTags.POSS_RESEND
            || tag == FixTags.SENDING_TIME
            || tag == FixTags.ORIG_SENDING_TIME;
    }

    /**
     * Appends header fields for raw build.
     */
    private void appendHeaderFields(StringBuilder sb, FIXMessage message, char delimiter) {
        appendIfPresent(sb, message, FixTags.BEGIN_STRING, delimiter);
        appendIfPresent(sb, message, FixTags.BODY_LENGTH, delimiter);
        appendIfPresent(sb, message, FixTags.MSG_TYPE, delimiter);
        appendIfPresent(sb, message, FixTags.SENDER_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.TARGET_COMP_ID, delimiter);
        appendIfPresent(sb, message, FixTags.MSG_SEQ_NUM, delimiter);
        appendIfPresent(sb, message, FixTags.SENDING_TIME, delimiter);
    }

    /**
     * Appends body fields for raw build.
     */
    private void appendBodyFields(StringBuilder sb, FIXMessage message, char delimiter) {
        Map<Integer, String> allFields = message.getAllFields();
        for (Map.Entry<Integer, String> entry : allFields.entrySet()) {
            int tag = entry.getKey();
            if (FixTags.isHeaderField(tag) || FixTags.isTrailerField(tag)) {
                continue;
            }
            sb.append(tag).append("=").append(entry.getValue()).append(delimiter);
        }
    }

    /**
     * Appends trailer fields for raw build.
     */
    private void appendTrailerFields(StringBuilder sb, FIXMessage message, char delimiter) {
        appendIfPresent(sb, message, FixTags.CHECKSUM, delimiter);
    }

    /**
     * Calculates the body length for a message.
     * 
     * @param message the message
     * @param delimiter the delimiter
     * @return the body length
     */
    public int calculateBodyLength(FIXMessage message, char delimiter) {
        String body = buildBody(message, delimiter);
        return body.length();
    }
}
