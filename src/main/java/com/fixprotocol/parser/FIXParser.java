package com.fixprotocol.parser;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.core.FIXMessage;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Parser for converting raw FIX message strings into {@link FIXMessage} objects.
 * 
 * <p>This parser handles both standard FIX messages with SOH delimiters and
 * test messages with pipe (|) delimiters.</p>
 * 
 * <h2>Supported Input Formats</h2>
 * <ul>
 *   <li>Standard: {@code 8=FIX.4.4\u00019=70\u000135=A\u0001...}</li>
 *   <li>Test/Debug: {@code 8=FIX.4.4|9=70|35=A|...}</li>
 * </ul>
 * 
 * <h2>Validation</h2>
 * <p>By default, the parser validates:</p>
 * <ul>
 *   <li>Message structure (BeginString first, CheckSum last)</li>
 *   <li>Checksum value</li>
 *   <li>Body length</li>
 *   <li>Required header fields</li>
 * </ul>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * FIXParser parser = new FIXParser();
 * 
 * // Parse a message with validation
 * String raw = "8=FIX.4.4|9=70|35=A|49=SENDER|56=TARGET|34=1|52=20260207-10:00:00|98=0|108=30|10=128|";
 * FIXMessage message = parser.parse(raw);
 * 
 * // Parse without validation (for debugging)
 * FIXMessage message2 = parser.parse(raw, false);
 * 
 * // Access fields
 * String msgType = message.getMsgType();  // "A"
 * String sender = message.getSenderCompID();  // "SENDER"
 * }</pre>
 * 
 * @since 1.0.0
 * @see FIXMessage
 * @see FIXBuilder
 */
@Slf4j
public class FIXParser {

    /** SOH (Start of Header) character - standard FIX delimiter */
    public static final char SOH = '\u0001';

    /** Pipe character - alternative delimiter for testing */
    public static final char PIPE = '|';

    /** Equals character - tag/value separator */
    public static final char EQUALS = '=';

    /** Whether to validate messages by default */
    private final boolean validateByDefault;

    /**
     * Creates a parser with validation enabled by default.
     */
    public FIXParser() {
        this(true);
    }

    /**
     * Creates a parser with configurable default validation.
     * 
     * @param validateByDefault whether to validate messages by default
     */
    public FIXParser(boolean validateByDefault) {
        this.validateByDefault = validateByDefault;
    }

    /**
     * Parses a raw FIX message string into a FIXMessage object.
     * 
     * @param rawMessage the raw FIX message string
     * @return the parsed FIXMessage
     * @throws FIXParseException if parsing fails
     */
    public FIXMessage parse(String rawMessage) {
        return parse(rawMessage, validateByDefault);
    }

    /**
     * Parses a raw FIX message string with optional validation.
     * 
     * @param rawMessage the raw FIX message string
     * @param validate whether to validate the message
     * @return the parsed FIXMessage
     * @throws FIXParseException if parsing fails
     */
    public FIXMessage parse(String rawMessage, boolean validate) {
        if (rawMessage == null || rawMessage.isEmpty()) {
            throw new FIXParseException("Raw message cannot be null or empty");
        }

        log.debug("Parsing FIX message: length={}", rawMessage.length());

        // Detect the delimiter
        char delimiter = detectDelimiter(rawMessage);
        log.debug("Detected delimiter: {}", delimiter == SOH ? "SOH" : "PIPE");

        // Split into fields
        String[] fieldStrings = splitIntoFields(rawMessage, delimiter);
        if (fieldStrings.length < 3) {
            throw new FIXParseException("Message has too few fields: " + fieldStrings.length, rawMessage);
        }

        // Parse each field
        FIXMessage message = new FIXMessage();
        for (String fieldStr : fieldStrings) {
            if (fieldStr.isEmpty()) {
                continue;
            }
            Map.Entry<Integer, String> field = parseField(fieldStr);
            if (field != null) {
                message.setField(field.getKey(), field.getValue());
            }
        }

        // Validate if required
        if (validate) {
            validateMessage(message, rawMessage, delimiter);
        }

        log.debug("Successfully parsed message: type={}, fields={}", 
            message.getMsgType(), message.getFieldCount());

        return message;
    }

    /**
     * Parses a raw FIX message from a byte array.
     * 
     * @param rawBytes the raw FIX message bytes
     * @return the parsed FIXMessage
     * @throws FIXParseException if parsing fails
     */
    public FIXMessage parse(byte[] rawBytes) {
        return parse(rawBytes, validateByDefault);
    }

    /**
     * Parses a raw FIX message from a byte array with optional validation.
     * 
     * @param rawBytes the raw FIX message bytes
     * @param validate whether to validate the message
     * @return the parsed FIXMessage
     * @throws FIXParseException if parsing fails
     */
    public FIXMessage parse(byte[] rawBytes, boolean validate) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new FIXParseException("Raw bytes cannot be null or empty");
        }
        String rawMessage = new String(rawBytes, StandardCharsets.US_ASCII);
        return parse(rawMessage, validate);
    }

    /**
     * Extracts a specific field value from a raw message without full parsing.
     * Useful for quick field lookup without creating a FIXMessage object.
     * 
     * @param rawMessage the raw FIX message
     * @param tag the tag to extract
     * @return the field value, or null if not found
     */
    public String extractField(String rawMessage, int tag) {
        if (rawMessage == null || rawMessage.isEmpty()) {
            return null;
        }

        char delimiter = detectDelimiter(rawMessage);
        String tagPrefix = tag + "=";

        // Find the tag
        int tagStart = -1;
        
        // Check if message starts with this tag
        if (rawMessage.startsWith(tagPrefix)) {
            tagStart = 0;
        } else {
            // Look for delimiter + tag
            int pos = rawMessage.indexOf(String.valueOf(delimiter) + tagPrefix);
            if (pos >= 0) {
                tagStart = pos + 1;
            }
        }

        if (tagStart < 0) {
            return null;
        }

        // Find the value
        int valueStart = tagStart + tagPrefix.length();
        int valueEnd = rawMessage.indexOf(delimiter, valueStart);
        if (valueEnd < 0) {
            valueEnd = rawMessage.length();
        }

        return rawMessage.substring(valueStart, valueEnd);
    }

    /**
     * Quickly checks if a raw message is a specific message type.
     * 
     * @param rawMessage the raw FIX message
     * @param msgType the message type to check
     * @return true if the message is the specified type
     */
    public boolean isMessageType(String rawMessage, String msgType) {
        String actualType = extractField(rawMessage, FixTags.MSG_TYPE);
        return msgType != null && msgType.equals(actualType);
    }

    /**
     * Computes the total byte length of the first complete FIX message in a raw string.
     * Uses the same body/trailer semantics as parsing: body starts after tag 9, trailer is "10=XXX" + delimiter.
     * <p>
     * Use this for framing (e.g. {@link MessageFramer}) so message-boundary logic lives in one place.
     * </p>
     *
     * @param rawMessage raw bytes as string (US-ASCII); may contain more than one message
     * @return length of the first message in characters, or -1 if not enough data to determine (incomplete header)
     * @throws FIXParseException if the prefix does not start with "8=" or BodyLength (tag 9) is invalid
     */
    public static int computeMessageLength(String rawMessage) {
        if (rawMessage == null || rawMessage.length() < 12) {
            return -1;
        }
        if (!rawMessage.startsWith("8=")) {
            throw new FIXParseException("FIX message must start with 8=",
                rawMessage.substring(0, Math.min(rawMessage.length(), 20)));
        }
        char delimiter = detectDelimiterStatic(rawMessage);
        int bodyStart = findBodyStartStatic(rawMessage, delimiter);
        if (bodyStart < 0) {
            return -1;
        }
        String bodyLengthStr = extractFieldStatic(rawMessage, FixTags.BODY_LENGTH, delimiter);
        if (bodyLengthStr == null || bodyLengthStr.isEmpty()) {
            return -1;
        }
        int bodyLength;
        try {
            bodyLength = Integer.parseInt(bodyLengthStr);
        } catch (NumberFormatException e) {
            throw new FIXParseException("Invalid BodyLength (Tag 9) value", FixTags.BODY_LENGTH,
                rawMessage.substring(0, Math.min(rawMessage.length(), 80)));
        }
        if (bodyLength < 0 || bodyLength > 1_000_000) {
            throw new FIXParseException("BodyLength out of range: " + bodyLength, FixTags.BODY_LENGTH,
                rawMessage.substring(0, Math.min(rawMessage.length(), 80)));
        }
        return bodyStart + bodyLength + TRAILER_LENGTH;
    }

    /** Trailer length: "10=" + 3-digit checksum + 1 delimiter. */
    private static final int TRAILER_LENGTH = 6;

    private static char detectDelimiterStatic(String rawMessage) {
        if (rawMessage.indexOf(SOH) >= 0) {
            return SOH;
        }
        if (rawMessage.indexOf(PIPE) >= 0) {
            return PIPE;
        }
        return SOH;
    }

    private static int findBodyStartStatic(String rawMessage, char delimiter) {
        int tag9Pos = rawMessage.indexOf("9=");
        if (tag9Pos < 0) {
            return -1;
        }
        // Delimiter that terminates the BodyLength value (after "9=NNN"); search from after "9="
        int delimiterAfterTag9 = rawMessage.indexOf(delimiter, tag9Pos + 2);
        if (delimiterAfterTag9 < 0) {
            return -1;
        }
        return delimiterAfterTag9 + 1;
    }

    private static String extractFieldStatic(String rawMessage, int tag, char delimiter) {
        String tagPrefix = tag + "=";
        int tagStart = rawMessage.startsWith(tagPrefix) ? 0 : rawMessage.indexOf(delimiter + tagPrefix);
        if (tagStart < 0) {
            return null;
        }
        if (tagStart > 0) {
            tagStart += 1; // skip delimiter
        }
        int valueStart = tagStart + tagPrefix.length();
        int valueEnd = rawMessage.indexOf(delimiter, valueStart);
        if (valueEnd < 0) {
            valueEnd = rawMessage.length();
        }
        return rawMessage.substring(valueStart, valueEnd);
    }

    // ========================================================================
    // PRIVATE HELPER METHODS
    // ========================================================================

    /**
     * Detects the delimiter used in the message.
     * 
     * @param rawMessage the raw message
     * @return the detected delimiter (SOH or PIPE)
     */
    private char detectDelimiter(String rawMessage) {
        // Check for SOH character
        if (rawMessage.indexOf(SOH) >= 0) {
            return SOH;
        }
        // Check for pipe character
        if (rawMessage.indexOf(PIPE) >= 0) {
            return PIPE;
        }
        // Default to SOH
        return SOH;
    }

    /**
     * Splits the message into field strings.
     * 
     * @param rawMessage the raw message
     * @param delimiter the delimiter to use
     * @return array of field strings
     */
    private String[] splitIntoFields(String rawMessage, char delimiter) {
        // Split by delimiter (quote so pipe '|' is not treated as regex alternation)
        return rawMessage.split(Pattern.quote(String.valueOf(delimiter)));
    }

    /**
     * Parses a single field string into tag/value pair.
     * 
     * @param fieldStr the field string (e.g., "35=D")
     * @return the tag/value entry, or null if invalid
     * @throws FIXParseException if the field format is invalid
     */
    private Map.Entry<Integer, String> parseField(String fieldStr) {
        if (fieldStr == null || fieldStr.isEmpty()) {
            return null;
        }

        // Find the equals sign
        int equalsPos = fieldStr.indexOf(EQUALS);
        if (equalsPos <= 0) {
            throw new FIXParseException("Invalid field format (missing '='): " + fieldStr);
        }

        // Extract tag
        String tagStr = fieldStr.substring(0, equalsPos);
        int tag;
        try {
            tag = Integer.parseInt(tagStr);
        } catch (NumberFormatException e) {
            throw new FIXParseException("Invalid tag number: " + tagStr, e);
        }

        if (tag <= 0) {
            throw new FIXParseException("Tag must be positive: " + tag);
        }

        // Extract value (everything after '=')
        String value = fieldStr.substring(equalsPos + 1);

        return new AbstractMap.SimpleEntry<>(tag, value);
    }

    /**
     * Validates the parsed message.
     * 
     * @param message the parsed message
     * @param rawMessage the original raw message
     * @param delimiter the delimiter used
     * @throws FIXParseException if validation fails
     */
    private void validateMessage(FIXMessage message, String rawMessage, char delimiter) {
        // Validate BeginString is present
        if (!message.hasField(FixTags.BEGIN_STRING)) {
            throw new FIXParseException("Missing required field: BeginString (Tag 8)", 
                FixTags.BEGIN_STRING, rawMessage);
        }

        // Validate BeginString is first
        validateFieldOrder(rawMessage, delimiter);

        // Validate MsgType is present
        if (!message.hasField(FixTags.MSG_TYPE)) {
            throw new FIXParseException("Missing required field: MsgType (Tag 35)", 
                FixTags.MSG_TYPE, rawMessage);
        }

        // Validate BodyLength is present
        if (!message.hasField(FixTags.BODY_LENGTH)) {
            throw new FIXParseException("Missing required field: BodyLength (Tag 9)", 
                FixTags.BODY_LENGTH, rawMessage);
        }

        // Validate CheckSum is present
        if (!message.hasField(FixTags.CHECKSUM)) {
            throw new FIXParseException("Missing required field: CheckSum (Tag 10)", 
                FixTags.CHECKSUM, rawMessage);
        }

        // Validate checksum value
        validateChecksum(rawMessage);

        // Validate body length
        validateBodyLength(message, rawMessage, delimiter);

        log.debug("Message validation passed");
    }

    /**
     * Validates that fields appear in the correct order.
     * 
     * @param rawMessage the raw message
     * @param delimiter the delimiter
     * @throws FIXParseException if order is wrong
     */
    private void validateFieldOrder(String rawMessage, char delimiter) {
        // BeginString (8) must be first
        if (!rawMessage.startsWith("8=")) {
            throw new FIXParseException("BeginString (Tag 8) must be the first field", rawMessage);
        }

        // BodyLength (9) must be second
        String[] fields = rawMessage.split(Pattern.quote(String.valueOf(delimiter)));
        if (fields.length >= 2 && !fields[1].startsWith("9=")) {
            throw new FIXParseException("BodyLength (Tag 9) must be the second field", rawMessage);
        }

        // MsgType (35) must be third
        if (fields.length >= 3 && !fields[2].startsWith("35=")) {
            throw new FIXParseException("MsgType (Tag 35) must be the third field", rawMessage);
        }

        // CheckSum (10) must be last
        String lastField = fields[fields.length - 1];
        if (lastField.isEmpty() && fields.length >= 2) {
            lastField = fields[fields.length - 2];
        }
        if (!lastField.startsWith("10=")) {
            throw new FIXParseException("CheckSum (Tag 10) must be the last field", rawMessage);
        }
    }

    /**
     * Validates the checksum.
     * 
     * @param rawMessage the raw message
     * @throws FIXParseException if checksum is invalid
     */
    private void validateChecksum(String rawMessage) {
        if (!ChecksumCalculator.verify(rawMessage)) {
            String expected = ChecksumCalculator.extractChecksum(rawMessage);
            
            // Calculate what it should be
            int checksumPos = findChecksumPosition(rawMessage);
            if (checksumPos > 0) {
                String contentBeforeChecksum = rawMessage.substring(0, checksumPos);
                String calculated = ChecksumCalculator.calculate(contentBeforeChecksum);
                throw new FIXParseException(
                    "Invalid checksum: expected=" + calculated + ", actual=" + expected,
                    FixTags.CHECKSUM, rawMessage);
            }
            throw new FIXParseException("Invalid checksum: " + expected, FixTags.CHECKSUM, rawMessage);
        }
    }

    /**
     * Finds the position of the checksum field.
     * 
     * @param rawMessage the raw message
     * @return the position of "10=", or -1 if not found
     */
    private int findChecksumPosition(String rawMessage) {
        int pos = rawMessage.lastIndexOf(SOH + "10=");
        if (pos >= 0) {
            return pos + 1;
        }
        pos = rawMessage.lastIndexOf(PIPE + "10=");
        if (pos >= 0) {
            return pos + 1;
        }
        return -1;
    }

    /**
     * Validates the body length.
     * 
     * @param message the parsed message
     * @param rawMessage the raw message
     * @param delimiter the delimiter
     * @throws FIXParseException if body length is invalid
     */
    private void validateBodyLength(FIXMessage message, String rawMessage, char delimiter) {
        int expectedLength = message.getFieldAsInt(FixTags.BODY_LENGTH, -1);
        if (expectedLength < 0) {
            return; // Already validated presence
        }

        // Calculate actual body length
        // Body starts after "8=XXX|9=XXX|" and ends before "10=XXX|"
        int bodyStart = findBodyStart(rawMessage, delimiter);
        int bodyEnd = findChecksumPosition(rawMessage);

        if (bodyStart < 0 || bodyEnd < 0 || bodyEnd <= bodyStart) {
            throw new FIXParseException("Cannot calculate body length - invalid message structure", rawMessage);
        }

        int actualLength = bodyEnd - bodyStart;

        if (actualLength != expectedLength) {
            throw new FIXParseException(
                "Invalid body length: expected=" + expectedLength + ", actual=" + actualLength,
                FixTags.BODY_LENGTH, rawMessage);
        }
    }

    /**
     * Finds the start of the message body (after Tag 9).
     * 
     * @param rawMessage the raw message
     * @param delimiter the delimiter
     * @return the body start position
     */
    private int findBodyStart(String rawMessage, char delimiter) {
        // Body starts after "9=XXX|"
        int tag9Pos = rawMessage.indexOf("9=");
        if (tag9Pos < 0) {
            return -1;
        }
        int delimiterAfterTag9 = rawMessage.indexOf(delimiter, tag9Pos);
        if (delimiterAfterTag9 < 0) {
            return -1;
        }
        return delimiterAfterTag9 + 1;
    }
}
