package com.fixprotocol.constants;

/**
 * FIX Message Type Constants (Tag 35 values).
 * 
 * <p>This class contains all standard FIX 4.4 message type values.
 * Message types are categorized into Session and Application messages.</p>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * import static com.fixprotocol.constants.MsgType.*;
 * 
 * if (LOGON.equals(message.getMsgType())) {
 *     handleLogon(message);
 * } else if (NEW_ORDER_SINGLE.equals(message.getMsgType())) {
 *     handleNewOrder(message);
 * }
 * }</pre>
 * 
 * @since 1.0.0
 */
public final class MsgType {

    private MsgType() {
        // Prevent instantiation - utility class
    }

    // ========================================================================
    // SESSION LEVEL MESSAGES (Admin Messages)
    // ========================================================================

    /** Heartbeat - Keep-alive message */
    public static final String HEARTBEAT = "0";

    /** Test Request - Request heartbeat response */
    public static final String TEST_REQUEST = "1";

    /** Resend Request - Request message retransmission */
    public static final String RESEND_REQUEST = "2";

    /** Reject - Session-level reject */
    public static final String REJECT = "3";

    /** Sequence Reset - Reset sequence numbers */
    public static final String SEQUENCE_RESET = "4";

    /** Logout - End session */
    public static final String LOGOUT = "5";

    /** Logon - Establish session */
    public static final String LOGON = "A";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Pre-Trade
    // ========================================================================

    /** Indication of Interest */
    public static final String INDICATION_OF_INTEREST = "6";

    /** Advertisement */
    public static final String ADVERTISEMENT = "7";

    /** Quote Request */
    public static final String QUOTE_REQUEST = "R";

    /** Quote */
    public static final String QUOTE = "S";

    /** Quote Cancel */
    public static final String QUOTE_CANCEL = "Z";

    /** Quote Status Request */
    public static final String QUOTE_STATUS_REQUEST = "a";

    /** Quote Acknowledgement */
    public static final String QUOTE_ACKNOWLEDGEMENT = "b";

    /** Mass Quote */
    public static final String MASS_QUOTE = "i";

    /** Mass Quote Acknowledgement */
    public static final String MASS_QUOTE_ACKNOWLEDGEMENT = "b";

    /** RFQ Request */
    public static final String RFQ_REQUEST = "AH";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Trade
    // ========================================================================

    /** New Order - Single */
    public static final String NEW_ORDER_SINGLE = "D";

    /** New Order - List */
    public static final String NEW_ORDER_LIST = "E";

    /** Order Cancel Request */
    public static final String ORDER_CANCEL_REQUEST = "F";

    /** Order Cancel/Replace Request */
    public static final String ORDER_CANCEL_REPLACE_REQUEST = "G";

    /** Order Status Request */
    public static final String ORDER_STATUS_REQUEST = "H";

    /** Execution Report */
    public static final String EXECUTION_REPORT = "8";

    /** Order Cancel Reject */
    public static final String ORDER_CANCEL_REJECT = "9";

    /** New Order - Cross */
    public static final String NEW_ORDER_CROSS = "s";

    /** Cross Order Cancel/Replace Request */
    public static final String CROSS_ORDER_CANCEL_REPLACE_REQUEST = "t";

    /** Cross Order Cancel Request */
    public static final String CROSS_ORDER_CANCEL_REQUEST = "u";

    /** New Order - Multileg */
    public static final String NEW_ORDER_MULTILEG = "AB";

    /** Multileg Order Cancel/Replace */
    public static final String MULTILEG_ORDER_CANCEL_REPLACE = "AC";

    /** List Status */
    public static final String LIST_STATUS = "N";

    /** List Execute */
    public static final String LIST_EXECUTE = "L";

    /** List Cancel Request */
    public static final String LIST_CANCEL_REQUEST = "K";

    /** List Status Request */
    public static final String LIST_STATUS_REQUEST = "M";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Post-Trade
    // ========================================================================

    /** Allocation Instruction */
    public static final String ALLOCATION_INSTRUCTION = "J";

    /** Allocation Instruction Ack */
    public static final String ALLOCATION_INSTRUCTION_ACK = "P";

    /** Allocation Report */
    public static final String ALLOCATION_REPORT = "AS";

    /** Allocation Report Ack */
    public static final String ALLOCATION_REPORT_ACK = "AT";

    /** Settlement Instructions */
    public static final String SETTLEMENT_INSTRUCTIONS = "T";

    /** Trade Capture Report Request */
    public static final String TRADE_CAPTURE_REPORT_REQUEST = "AD";

    /** Trade Capture Report */
    public static final String TRADE_CAPTURE_REPORT = "AE";

    /** Trade Capture Report Request Ack */
    public static final String TRADE_CAPTURE_REPORT_REQUEST_ACK = "AQ";

    /** Trade Capture Report Ack */
    public static final String TRADE_CAPTURE_REPORT_ACK = "AR";

    /** Confirmation */
    public static final String CONFIRMATION = "AK";

    /** Confirmation Ack */
    public static final String CONFIRMATION_ACK = "AU";

    /** Confirmation Request */
    public static final String CONFIRMATION_REQUEST = "BH";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Market Data
    // ========================================================================

    /** Market Data Request */
    public static final String MARKET_DATA_REQUEST = "V";

    /** Market Data - Snapshot/Full Refresh */
    public static final String MARKET_DATA_SNAPSHOT_FULL_REFRESH = "W";

    /** Market Data - Incremental Refresh */
    public static final String MARKET_DATA_INCREMENTAL_REFRESH = "X";

    /** Market Data Request Reject */
    public static final String MARKET_DATA_REQUEST_REJECT = "Y";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Security Information
    // ========================================================================

    /** Security Definition Request */
    public static final String SECURITY_DEFINITION_REQUEST = "c";

    /** Security Definition */
    public static final String SECURITY_DEFINITION = "d";

    /** Security Status Request */
    public static final String SECURITY_STATUS_REQUEST = "e";

    /** Security Status */
    public static final String SECURITY_STATUS = "f";

    /** Security Type Request */
    public static final String SECURITY_TYPE_REQUEST = "v";

    /** Security Types */
    public static final String SECURITY_TYPES = "w";

    /** Security List Request */
    public static final String SECURITY_LIST_REQUEST = "x";

    /** Security List */
    public static final String SECURITY_LIST = "y";

    /** Derivative Security List Request */
    public static final String DERIVATIVE_SECURITY_LIST_REQUEST = "z";

    /** Derivative Security List */
    public static final String DERIVATIVE_SECURITY_LIST = "AA";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Trading Session
    // ========================================================================

    /** Trading Session Status Request */
    public static final String TRADING_SESSION_STATUS_REQUEST = "g";

    /** Trading Session Status */
    public static final String TRADING_SESSION_STATUS = "h";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Business Messages
    // ========================================================================

    /** Business Message Reject */
    public static final String BUSINESS_MESSAGE_REJECT = "j";

    /** News */
    public static final String NEWS = "B";

    /** Email */
    public static final String EMAIL = "C";

    // ========================================================================
    // APPLICATION LEVEL MESSAGES - Position
    // ========================================================================

    /** Position Report */
    public static final String POSITION_REPORT = "AP";

    /** Request For Positions */
    public static final String REQUEST_FOR_POSITIONS = "AN";

    /** Request For Positions Ack */
    public static final String REQUEST_FOR_POSITIONS_ACK = "AO";

    // ========================================================================
    // UTILITY METHODS
    // ========================================================================

    /**
     * Check if a message type is a session-level (admin) message.
     * 
     * @param msgType the message type
     * @return true if it's a session-level message
     */
    public static boolean isSessionMessage(String msgType) {
        if (msgType == null) {
            return false;
        }
        return HEARTBEAT.equals(msgType)
            || TEST_REQUEST.equals(msgType)
            || RESEND_REQUEST.equals(msgType)
            || REJECT.equals(msgType)
            || SEQUENCE_RESET.equals(msgType)
            || LOGOUT.equals(msgType)
            || LOGON.equals(msgType);
    }

    /**
     * Check if a message type is an application-level message.
     * 
     * @param msgType the message type
     * @return true if it's an application-level message
     */
    public static boolean isApplicationMessage(String msgType) {
        return msgType != null && !isSessionMessage(msgType);
    }

    /**
     * Get a human-readable description of the message type.
     * 
     * @param msgType the message type
     * @return the description or "Unknown" if not found
     */
    public static String getDescription(String msgType) {
        if (msgType == null) {
            return "Unknown";
        }
        switch (msgType) {
            // Session messages
            case HEARTBEAT: return "Heartbeat";
            case TEST_REQUEST: return "Test Request";
            case RESEND_REQUEST: return "Resend Request";
            case REJECT: return "Reject";
            case SEQUENCE_RESET: return "Sequence Reset";
            case LOGOUT: return "Logout";
            case LOGON: return "Logon";
            
            // Trade messages
            case NEW_ORDER_SINGLE: return "New Order - Single";
            case NEW_ORDER_LIST: return "New Order - List";
            case ORDER_CANCEL_REQUEST: return "Order Cancel Request";
            case ORDER_CANCEL_REPLACE_REQUEST: return "Order Cancel/Replace Request";
            case ORDER_STATUS_REQUEST: return "Order Status Request";
            case EXECUTION_REPORT: return "Execution Report";
            case ORDER_CANCEL_REJECT: return "Order Cancel Reject";
            
            // Market data
            case MARKET_DATA_REQUEST: return "Market Data Request";
            case MARKET_DATA_SNAPSHOT_FULL_REFRESH: return "Market Data Snapshot/Full Refresh";
            case MARKET_DATA_INCREMENTAL_REFRESH: return "Market Data Incremental Refresh";
            case MARKET_DATA_REQUEST_REJECT: return "Market Data Request Reject";
            
            // Other
            case QUOTE_REQUEST: return "Quote Request";
            case QUOTE: return "Quote";
            case NEWS: return "News";
            case EMAIL: return "Email";
            case BUSINESS_MESSAGE_REJECT: return "Business Message Reject";
            
            default: return "Unknown (" + msgType + ")";
        }
    }
}
