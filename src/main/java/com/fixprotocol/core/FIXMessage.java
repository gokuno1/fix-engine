package com.fixprotocol.core;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Represents a FIX protocol message.
 * 
 * <p>A FIX message consists of a series of tag=value pairs. This class provides
 * methods to get, set, and manipulate these fields while preserving their order.</p>
 * 
 * <h2>Structure</h2>
 * <pre>
 * ┌──────────────┬────────────────────────────────┬─────────────────────┐
 * │    HEADER    │            BODY                │       TRAILER       │
 * ├──────────────┼────────────────────────────────┼─────────────────────┤
 * │ BeginString  │ Message-specific fields        │ CheckSum            │
 * │ BodyLength   │                                │                     │
 * │ MsgType      │                                │                     │
 * │ SenderCompID │                                │                     │
 * │ TargetCompID │                                │                     │
 * │ MsgSeqNum    │                                │                     │
 * │ SendingTime  │                                │                     │
 * └──────────────┴────────────────────────────────┴─────────────────────┘
 * </pre>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * FIXMessage message = new FIXMessage();
 * 
 * // Set header fields
 * message.setField(FixTags.BEGIN_STRING, "FIX.4.4");
 * message.setField(FixTags.MSG_TYPE, MsgType.NEW_ORDER_SINGLE);
 * message.setField(FixTags.SENDER_COMP_ID, "CLIENT");
 * message.setField(FixTags.TARGET_COMP_ID, "BROKER");
 * message.setField(FixTags.MSG_SEQ_NUM, 1);
 * message.setField(FixTags.SENDING_TIME, LocalDateTime.now());
 * 
 * // Set order fields
 * message.setField(FixTags.CL_ORD_ID, "ORD001");
 * message.setField(FixTags.SYMBOL, "AAPL");
 * message.setField(FixTags.SIDE, "1");  // Buy
 * message.setField(FixTags.ORDER_QTY, 100);
 * message.setField(FixTags.ORD_TYPE, "2");  // Limit
 * message.setField(FixTags.PRICE, 150.50);
 * 
 * // Access fields
 * String symbol = message.getField(FixTags.SYMBOL);  // "AAPL"
 * int qty = message.getFieldAsInt(FixTags.ORDER_QTY);  // 100
 * double price = message.getFieldAsDouble(FixTags.PRICE);  // 150.50
 * }</pre>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.parser.FIXParser
 * @see com.fixprotocol.parser.FIXBuilder
 */
public class FIXMessage {

    /** FIX timestamp format with milliseconds */
    private static final DateTimeFormatter FIX_TIMESTAMP_FORMAT = 
        DateTimeFormatter.ofPattern("yyyyMMdd-HH:mm:ss.SSS");

    /** FIX timestamp format without milliseconds */
    private static final DateTimeFormatter FIX_TIMESTAMP_FORMAT_NO_MILLIS = 
        DateTimeFormatter.ofPattern("yyyyMMdd-HH:mm:ss");

    /** 
     * Map of tag to value. Using LinkedHashMap to preserve insertion order.
     * This is important for building the raw message string.
     */
    private final Map<Integer, String> fields;

    /**
     * Creates an empty FIX message.
     */
    public FIXMessage() {
        this.fields = new LinkedHashMap<>();
    }

    /**
     * Creates a FIX message with initial fields.
     * 
     * @param fields initial fields (copied)
     */
    public FIXMessage(Map<Integer, String> fields) {
        this.fields = new LinkedHashMap<>(fields);
    }

    // ========================================================================
    // SETTER METHODS
    // ========================================================================

    /**
     * Sets a field with a string value.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, String value) {
        if (value != null) {
            fields.put(tag, value);
        }
        return this;
    }

    /**
     * Sets a field with an integer value.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, int value) {
        fields.put(tag, String.valueOf(value));
        return this;
    }

    /**
     * Sets a field with a long value.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, long value) {
        fields.put(tag, String.valueOf(value));
        return this;
    }

    /**
     * Sets a field with a double value.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, double value) {
        // Remove trailing zeros but keep at least one decimal place for prices
        String strValue;
        if (value == Math.floor(value)) {
            strValue = String.valueOf((long) value);
        } else {
            strValue = String.valueOf(value);
        }
        fields.put(tag, strValue);
        return this;
    }

    /**
     * Sets a field with a boolean value.
     * FIX uses 'Y' for true and 'N' for false.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, boolean value) {
        fields.put(tag, value ? "Y" : "N");
        return this;
    }

    /**
     * Sets a field with a char value.
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, char value) {
        fields.put(tag, String.valueOf(value));
        return this;
    }

    /**
     * Sets a field with a LocalDateTime value.
     * The value is formatted as YYYYMMDD-HH:MM:SS.sss
     * 
     * @param tag the field tag
     * @param value the field value
     * @return this message for method chaining
     */
    public FIXMessage setField(int tag, LocalDateTime value) {
        if (value != null) {
            fields.put(tag, value.format(FIX_TIMESTAMP_FORMAT));
        }
        return this;
    }

    // ========================================================================
    // GETTER METHODS
    // ========================================================================

    /**
     * Gets a field value as a string.
     * 
     * @param tag the field tag
     * @return the field value, or null if not present
     */
    public String getField(int tag) {
        return fields.get(tag);
    }

    /**
     * Gets a field value as a string with a default value.
     * 
     * @param tag the field tag
     * @param defaultValue the default value if field is not present
     * @return the field value or the default
     */
    public String getField(int tag, String defaultValue) {
        String value = fields.get(tag);
        return value != null ? value : defaultValue;
    }

    /**
     * Gets a field value as an integer.
     * 
     * @param tag the field tag
     * @return the field value as int
     * @throws NumberFormatException if the value is not a valid integer
     * @throws NullPointerException if the field is not present
     */
    public int getFieldAsInt(int tag) {
        String value = fields.get(tag);
        if (value == null) {
            throw new NullPointerException("Field not found: " + tag);
        }
        return Integer.parseInt(value);
    }

    /**
     * Gets a field value as an integer with a default value.
     * 
     * @param tag the field tag
     * @param defaultValue the default value if field is not present or invalid
     * @return the field value as int or the default
     */
    public int getFieldAsInt(int tag, int defaultValue) {
        String value = fields.get(tag);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Gets a field value as a long.
     * 
     * @param tag the field tag
     * @return the field value as long
     * @throws NumberFormatException if the value is not a valid long
     * @throws NullPointerException if the field is not present
     */
    public long getFieldAsLong(int tag) {
        String value = fields.get(tag);
        if (value == null) {
            throw new NullPointerException("Field not found: " + tag);
        }
        return Long.parseLong(value);
    }

    /**
     * Gets a field value as a double.
     * 
     * @param tag the field tag
     * @return the field value as double
     * @throws NumberFormatException if the value is not a valid double
     * @throws NullPointerException if the field is not present
     */
    public double getFieldAsDouble(int tag) {
        String value = fields.get(tag);
        if (value == null) {
            throw new NullPointerException("Field not found: " + tag);
        }
        return Double.parseDouble(value);
    }

    /**
     * Gets a field value as a double with a default value.
     * 
     * @param tag the field tag
     * @param defaultValue the default value if field is not present or invalid
     * @return the field value as double or the default
     */
    public double getFieldAsDouble(int tag, double defaultValue) {
        String value = fields.get(tag);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Gets a field value as a boolean.
     * FIX uses 'Y' for true and 'N' for false.
     * 
     * @param tag the field tag
     * @return true if value is 'Y', false otherwise
     */
    public boolean getFieldAsBoolean(int tag) {
        String value = fields.get(tag);
        return "Y".equals(value);
    }

    /**
     * Gets a field value as a char.
     * 
     * @param tag the field tag
     * @return the first character of the field value
     * @throws NullPointerException if the field is not present
     * @throws IllegalArgumentException if the field is empty
     */
    public char getFieldAsChar(int tag) {
        String value = fields.get(tag);
        if (value == null) {
            throw new NullPointerException("Field not found: " + tag);
        }
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Field is empty: " + tag);
        }
        return value.charAt(0);
    }

    /**
     * Gets a field value as a LocalDateTime.
     * 
     * @param tag the field tag
     * @return the parsed LocalDateTime
     * @throws NullPointerException if the field is not present
     */
    public LocalDateTime getFieldAsDateTime(int tag) {
        String value = fields.get(tag);
        if (value == null) {
            throw new NullPointerException("Field not found: " + tag);
        }
        // Try with milliseconds first, then without
        try {
            return LocalDateTime.parse(value, FIX_TIMESTAMP_FORMAT);
        } catch (Exception e) {
            return LocalDateTime.parse(value, FIX_TIMESTAMP_FORMAT_NO_MILLIS);
        }
    }

    /**
     * Checks if a field is present.
     * 
     * @param tag the field tag
     * @return true if the field is present
     */
    public boolean hasField(int tag) {
        return fields.containsKey(tag);
    }

    /**
     * Removes a field from the message.
     * 
     * @param tag the field tag to remove
     * @return the removed value, or null if not present
     */
    public String removeField(int tag) {
        return fields.remove(tag);
    }

    /**
     * Gets all fields as an unmodifiable map.
     * 
     * @return map of all fields (tag → value)
     */
    public Map<Integer, String> getAllFields() {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Gets the number of fields in this message.
     * 
     * @return the field count
     */
    public int getFieldCount() {
        return fields.size();
    }

    /**
     * Clears all fields from the message.
     */
    public void clear() {
        fields.clear();
    }

    // ========================================================================
    // CONVENIENCE METHODS FOR COMMON FIELDS
    // ========================================================================

    /**
     * Gets the BeginString (Tag 8) - FIX version.
     * 
     * @return the FIX version (e.g., "FIX.4.4")
     */
    public String getBeginString() {
        return getField(FixTags.BEGIN_STRING);
    }

    /**
     * Sets the BeginString (Tag 8) - FIX version.
     * 
     * @param version the FIX version (e.g., "FIX.4.4")
     * @return this message for method chaining
     */
    public FIXMessage setBeginString(String version) {
        return setField(FixTags.BEGIN_STRING, version);
    }

    /**
     * Gets the MsgType (Tag 35).
     * 
     * @return the message type
     */
    public String getMsgType() {
        return getField(FixTags.MSG_TYPE);
    }

    /**
     * Sets the MsgType (Tag 35).
     * 
     * @param msgType the message type
     * @return this message for method chaining
     */
    public FIXMessage setMsgType(String msgType) {
        return setField(FixTags.MSG_TYPE, msgType);
    }

    /**
     * Gets the SenderCompID (Tag 49).
     * 
     * @return the sender's firm identifier
     */
    public String getSenderCompID() {
        return getField(FixTags.SENDER_COMP_ID);
    }

    /**
     * Sets the SenderCompID (Tag 49).
     * 
     * @param senderCompID the sender's firm identifier
     * @return this message for method chaining
     */
    public FIXMessage setSenderCompID(String senderCompID) {
        return setField(FixTags.SENDER_COMP_ID, senderCompID);
    }

    /**
     * Gets the TargetCompID (Tag 56).
     * 
     * @return the receiver's firm identifier
     */
    public String getTargetCompID() {
        return getField(FixTags.TARGET_COMP_ID);
    }

    /**
     * Sets the TargetCompID (Tag 56).
     * 
     * @param targetCompID the receiver's firm identifier
     * @return this message for method chaining
     */
    public FIXMessage setTargetCompID(String targetCompID) {
        return setField(FixTags.TARGET_COMP_ID, targetCompID);
    }

    /**
     * Gets the MsgSeqNum (Tag 34).
     * 
     * @return the message sequence number
     */
    public int getMsgSeqNum() {
        return getFieldAsInt(FixTags.MSG_SEQ_NUM, 0);
    }

    /**
     * Sets the MsgSeqNum (Tag 34).
     * 
     * @param seqNum the message sequence number
     * @return this message for method chaining
     */
    public FIXMessage setMsgSeqNum(int seqNum) {
        return setField(FixTags.MSG_SEQ_NUM, seqNum);
    }

    /**
     * Gets the SendingTime (Tag 52).
     * 
     * @return the sending time as string
     */
    public String getSendingTime() {
        return getField(FixTags.SENDING_TIME);
    }

    /**
     * Sets the SendingTime (Tag 52).
     * 
     * @param sendingTime the sending time
     * @return this message for method chaining
     */
    public FIXMessage setSendingTime(LocalDateTime sendingTime) {
        return setField(FixTags.SENDING_TIME, sendingTime);
    }

    /**
     * Gets the CheckSum (Tag 10).
     * 
     * @return the checksum
     */
    public String getCheckSum() {
        return getField(FixTags.CHECKSUM);
    }

    /**
     * Checks if this is a session-level (admin) message.
     * 
     * @return true if this is a session message
     */
    public boolean isSessionMessage() {
        return MsgType.isSessionMessage(getMsgType());
    }

    /**
     * Checks if this is an application-level message.
     * 
     * @return true if this is an application message
     */
    public boolean isApplicationMessage() {
        return MsgType.isApplicationMessage(getMsgType());
    }

    // ========================================================================
    // COPY AND UTILITY METHODS
    // ========================================================================

    /**
     * Creates a deep copy of this message.
     * 
     * @return a new FIXMessage with the same fields
     */
    public FIXMessage copy() {
        return new FIXMessage(this.fields);
    }

    /**
     * Reverses the sender and target for creating a reply message.
     * Swaps SenderCompID ↔ TargetCompID and related sub-IDs.
     * 
     * @return a new FIXMessage with reversed routing
     */
    public FIXMessage reverseRoute() {
        FIXMessage reversed = new FIXMessage();
        
        // Copy all fields
        reversed.fields.putAll(this.fields);
        
        // Swap sender and target
        String sender = this.getSenderCompID();
        String target = this.getTargetCompID();
        
        if (sender != null) {
            reversed.setField(FixTags.TARGET_COMP_ID, sender);
        }
        if (target != null) {
            reversed.setField(FixTags.SENDER_COMP_ID, target);
        }
        
        // Swap sub IDs if present
        String senderSub = this.getField(FixTags.SENDER_SUB_ID);
        String targetSub = this.getField(FixTags.TARGET_SUB_ID);
        
        if (senderSub != null) {
            reversed.setField(FixTags.TARGET_SUB_ID, senderSub);
        }
        if (targetSub != null) {
            reversed.setField(FixTags.SENDER_SUB_ID, targetSub);
        }
        
        return reversed;
    }

    // ========================================================================
    // OBJECT METHODS
    // ========================================================================

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("FIXMessage{");
        sb.append("type=").append(MsgType.getDescription(getMsgType()));
        sb.append(", sender=").append(getSenderCompID());
        sb.append(", target=").append(getTargetCompID());
        sb.append(", seqNum=").append(getMsgSeqNum());
        sb.append(", fields=").append(fields.size());
        sb.append("}");
        return sb.toString();
    }

    /**
     * Returns a detailed string representation showing all fields.
     * 
     * @return detailed string with all tag=value pairs
     */
    public String toDetailedString() {
        StringBuilder sb = new StringBuilder();
        sb.append("FIXMessage {\n");
        for (Map.Entry<Integer, String> entry : fields.entrySet()) {
            int tag = entry.getKey();
            String value = entry.getValue();
            String tagName = FixTags.getTagName(tag);
            sb.append("  ").append(tag).append(" (").append(tagName).append(") = ").append(value).append("\n");
        }
        sb.append("}");
        return sb.toString();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        FIXMessage other = (FIXMessage) obj;
        return Objects.equals(fields, other.fields);
    }

    @Override
    public int hashCode() {
        return Objects.hash(fields);
    }
}
