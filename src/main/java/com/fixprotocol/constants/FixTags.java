package com.fixprotocol.constants;

/**
 * FIX Protocol Tag Constants.
 * 
 * <p>This class contains numeric constants for all standard FIX 4.4 tags.
 * Tags are organized by category for easier reference.</p>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * import static com.fixprotocol.constants.FixTags.*;
 * 
 * message.setField(MSG_TYPE, "D");
 * message.setField(SYMBOL, "AAPL");
 * String msgType = message.getField(MSG_TYPE);
 * }</pre>
 * 
 * @since 1.0.0
 */
public final class FixTags {

    private FixTags() {
        // Prevent instantiation - utility class
    }

    // ========================================================================
    // HEADER FIELDS (Standard Header)
    // ========================================================================

    /** BeginString - FIX version (e.g., "FIX.4.4") */
    public static final int BEGIN_STRING = 8;

    /** BodyLength - Length of message body in bytes */
    public static final int BODY_LENGTH = 9;

    /** MsgType - Type of message */
    public static final int MSG_TYPE = 35;

    /** SenderCompID - Sender's firm identifier */
    public static final int SENDER_COMP_ID = 49;

    /** TargetCompID - Receiver's firm identifier */
    public static final int TARGET_COMP_ID = 56;

    /** OnBehalfOfCompID - Trading partner's firm ID when routing */
    public static final int ON_BEHALF_OF_COMP_ID = 115;

    /** DeliverToCompID - Final destination firm ID */
    public static final int DELIVER_TO_COMP_ID = 128;

    /** SenderSubID - Sender's sub-identifier (e.g., trader ID) */
    public static final int SENDER_SUB_ID = 50;

    /** TargetSubID - Target's sub-identifier */
    public static final int TARGET_SUB_ID = 57;

    /** SenderLocationID - Sender's location ID */
    public static final int SENDER_LOCATION_ID = 142;

    /** TargetLocationID - Target's location ID */
    public static final int TARGET_LOCATION_ID = 143;

    /** MsgSeqNum - Message sequence number */
    public static final int MSG_SEQ_NUM = 34;

    /** SendingTime - Time message was sent (UTC) */
    public static final int SENDING_TIME = 52;

    /** OrigSendingTime - Original sending time for resends */
    public static final int ORIG_SENDING_TIME = 122;

    /** PossDupFlag - Possible duplicate flag */
    public static final int POSS_DUP_FLAG = 43;

    /** PossResend - Possible resend flag */
    public static final int POSS_RESEND = 97;

    // ========================================================================
    // TRAILER FIELDS
    // ========================================================================

    /** CheckSum - Message checksum (3 character, zero-padded) */
    public static final int CHECKSUM = 10;

    /** Signature - Digital signature */
    public static final int SIGNATURE = 89;

    /** SignatureLength - Length of signature */
    public static final int SIGNATURE_LENGTH = 93;

    // ========================================================================
    // SESSION LEVEL FIELDS
    // ========================================================================

    /** EncryptMethod - Encryption method (0=None) */
    public static final int ENCRYPT_METHOD = 98;

    /** HeartBtInt - Heartbeat interval in seconds */
    public static final int HEART_BT_INT = 108;

    /** TestReqID - Test request identifier */
    public static final int TEST_REQ_ID = 112;

    /** BeginSeqNo - First sequence number in resend request */
    public static final int BEGIN_SEQ_NO = 7;

    /** EndSeqNo - Last sequence number in resend request */
    public static final int END_SEQ_NO = 16;

    /** RefSeqNum - Reference sequence number */
    public static final int REF_SEQ_NUM = 45;

    /** RefTagID - Reference tag ID for reject */
    public static final int REF_TAG_ID = 371;

    /** RefMsgType - Reference message type for reject */
    public static final int REF_MSG_TYPE = 372;

    /** SessionRejectReason - Reason for session reject */
    public static final int SESSION_REJECT_REASON = 373;

    /** GapFillFlag - Gap fill flag for sequence reset */
    public static final int GAP_FILL_FLAG = 123;

    /** NewSeqNo - New sequence number for reset */
    public static final int NEW_SEQ_NO = 36;

    /** ResetSeqNumFlag - Reset sequence numbers on logon */
    public static final int RESET_SEQ_NUM_FLAG = 141;

    /** MaxMessageSize - Maximum message size */
    public static final int MAX_MESSAGE_SIZE = 383;

    // ========================================================================
    // AUTHENTICATION FIELDS
    // ========================================================================

    /** Username - Username for logon */
    public static final int USERNAME = 553;

    /** Password - Password for logon */
    public static final int PASSWORD = 554;

    /** NewPassword - New password for password change */
    public static final int NEW_PASSWORD = 925;

    /** RawDataLength - Length of raw data */
    public static final int RAW_DATA_LENGTH = 95;

    /** RawData - Raw data (e.g., for encryption) */
    public static final int RAW_DATA = 96;

    // ========================================================================
    // ORDER IDENTIFICATION FIELDS
    // ========================================================================

    /** ClOrdID - Client's unique order identifier */
    public static final int CL_ORD_ID = 11;

    /** OrderID - Broker/Exchange assigned order ID */
    public static final int ORDER_ID = 37;

    /** SecondaryOrderID - Secondary order ID */
    public static final int SECONDARY_ORDER_ID = 198;

    /** ClOrdLinkID - Client order link ID */
    public static final int CL_ORD_LINK_ID = 583;

    /** OrigClOrdID - Original client order ID (for cancel/replace) */
    public static final int ORIG_CL_ORD_ID = 41;

    /** ExecID - Unique execution identifier */
    public static final int EXEC_ID = 17;

    /** ExecRefID - Reference execution ID */
    public static final int EXEC_REF_ID = 19;

    /** SecondaryExecID - Secondary execution ID */
    public static final int SECONDARY_EXEC_ID = 527;

    // ========================================================================
    // INSTRUMENT IDENTIFICATION FIELDS
    // ========================================================================

    /** Symbol - Ticker symbol */
    public static final int SYMBOL = 55;

    /** SymbolSfx - Symbol suffix */
    public static final int SYMBOL_SFX = 65;

    /** SecurityID - Security identifier */
    public static final int SECURITY_ID = 48;

    /** SecurityIDSource - Source of security ID */
    public static final int SECURITY_ID_SOURCE = 22;

    /** SecurityType - Type of security */
    public static final int SECURITY_TYPE = 167;

    /** SecurityExchange - Exchange where security is traded */
    public static final int SECURITY_EXCHANGE = 207;

    /** MaturityMonthYear - Maturity month/year for derivatives */
    public static final int MATURITY_MONTH_YEAR = 200;

    /** MaturityDate - Maturity date */
    public static final int MATURITY_DATE = 541;

    /** StrikePrice - Strike price for options */
    public static final int STRIKE_PRICE = 202;

    /** PutOrCall - Put or call (options) */
    public static final int PUT_OR_CALL = 201;

    /** OptAttribute - Option attribute */
    public static final int OPT_ATTRIBUTE = 206;

    /** ContractMultiplier - Contract multiplier */
    public static final int CONTRACT_MULTIPLIER = 231;

    /** CFICode - Classification of Financial Instruments code */
    public static final int CFI_CODE = 461;

    // ========================================================================
    // ORDER FIELDS
    // ========================================================================

    /** Side - Side of order (Buy/Sell) */
    public static final int SIDE = 54;

    /** OrderQty - Order quantity */
    public static final int ORDER_QTY = 38;

    /** CashOrderQty - Cash order quantity */
    public static final int CASH_ORDER_QTY = 152;

    /** OrdType - Order type (Market, Limit, etc.) */
    public static final int ORD_TYPE = 40;

    /** Price - Limit price */
    public static final int PRICE = 44;

    /** StopPx - Stop price */
    public static final int STOP_PX = 99;

    /** Currency - Currency */
    public static final int CURRENCY = 15;

    /** TimeInForce - Time in force */
    public static final int TIME_IN_FORCE = 59;

    /** ExpireDate - Expiration date */
    public static final int EXPIRE_DATE = 432;

    /** ExpireTime - Expiration time */
    public static final int EXPIRE_TIME = 126;

    /** TransactTime - Time of transaction */
    public static final int TRANSACT_TIME = 60;

    /** HandlInst - Handling instructions */
    public static final int HANDL_INST = 21;

    /** ExecInst - Execution instructions */
    public static final int EXEC_INST = 18;

    /** MinQty - Minimum quantity */
    public static final int MIN_QTY = 110;

    /** MaxFloor - Maximum floor (display quantity) */
    public static final int MAX_FLOOR = 111;

    /** PositionEffect - Position effect (Open/Close) */
    public static final int POSITION_EFFECT = 77;

    /** Account - Account identifier */
    public static final int ACCOUNT = 1;

    /** AccountType - Account type */
    public static final int ACCOUNT_TYPE = 581;

    // ========================================================================
    // EXECUTION / FILL FIELDS
    // ========================================================================

    /** OrdStatus - Order status */
    public static final int ORD_STATUS = 39;

    /** ExecType - Execution type */
    public static final int EXEC_TYPE = 150;

    /** OrdRejReason - Order rejection reason */
    public static final int ORD_REJ_REASON = 103;

    /** CxlRejReason - Cancel rejection reason */
    public static final int CXL_REJ_REASON = 102;

    /** CxlRejResponseTo - Cancel reject response to */
    public static final int CXL_REJ_RESPONSE_TO = 434;

    /** ExecRestatementReason - Execution restatement reason */
    public static final int EXEC_RESTATEMENT_REASON = 378;

    /** LastQty - Quantity of last fill */
    public static final int LAST_QTY = 32;

    /** LastPx - Price of last fill */
    public static final int LAST_PX = 31;

    /** LastMkt - Last market */
    public static final int LAST_MKT = 30;

    /** LeavesQty - Remaining quantity */
    public static final int LEAVES_QTY = 151;

    /** CumQty - Cumulative filled quantity */
    public static final int CUM_QTY = 14;

    /** AvgPx - Average fill price */
    public static final int AVG_PX = 6;

    /** TradeDate - Trade date */
    public static final int TRADE_DATE = 75;

    /** DayOrderQty - Day order quantity */
    public static final int DAY_ORDER_QTY = 424;

    /** DayCumQty - Day cumulative quantity */
    public static final int DAY_CUM_QTY = 425;

    /** DayAvgPx - Day average price */
    public static final int DAY_AVG_PX = 426;

    // ========================================================================
    // TEXT / DESCRIPTION FIELDS
    // ========================================================================

    /** Text - Free format text */
    public static final int TEXT = 58;

    /** EncodedTextLen - Encoded text length */
    public static final int ENCODED_TEXT_LEN = 354;

    /** EncodedText - Encoded text */
    public static final int ENCODED_TEXT = 355;

    // ========================================================================
    // MARKET DATA FIELDS
    // ========================================================================

    /** MDReqID - Market data request ID */
    public static final int MD_REQ_ID = 262;

    /** SubscriptionRequestType - Subscription request type */
    public static final int SUBSCRIPTION_REQUEST_TYPE = 263;

    /** MarketDepth - Market depth */
    public static final int MARKET_DEPTH = 264;

    /** MDUpdateType - Market data update type */
    public static final int MD_UPDATE_TYPE = 265;

    /** NoMDEntryTypes - Number of MD entry types */
    public static final int NO_MD_ENTRY_TYPES = 267;

    /** MDEntryType - Market data entry type */
    public static final int MD_ENTRY_TYPE = 269;

    /** NoMDEntries - Number of market data entries */
    public static final int NO_MD_ENTRIES = 268;

    /** MDEntryPx - Market data entry price */
    public static final int MD_ENTRY_PX = 270;

    /** MDEntrySize - Market data entry size */
    public static final int MD_ENTRY_SIZE = 271;

    /** MDEntryDate - Market data entry date */
    public static final int MD_ENTRY_DATE = 272;

    /** MDEntryTime - Market data entry time */
    public static final int MD_ENTRY_TIME = 273;

    /** NoRelatedSym - Number of related symbols */
    public static final int NO_RELATED_SYM = 146;

    // ========================================================================
    // COMMISSION FIELDS
    // ========================================================================

    /** Commission - Commission amount */
    public static final int COMMISSION = 12;

    /** CommType - Commission type */
    public static final int COMM_TYPE = 13;

    // ========================================================================
    // ALLOCATION FIELDS
    // ========================================================================

    /** AllocID - Allocation ID */
    public static final int ALLOC_ID = 70;

    /** AllocTransType - Allocation transaction type */
    public static final int ALLOC_TRANS_TYPE = 71;

    /** NoAllocs - Number of allocations */
    public static final int NO_ALLOCS = 78;

    /** AllocAccount - Allocation account */
    public static final int ALLOC_ACCOUNT = 79;

    /** AllocQty - Allocated quantity */
    public static final int ALLOC_QTY = 80;

    // ========================================================================
    // PARTY IDENTIFICATION FIELDS
    // ========================================================================

    /** NoPartyIDs - Number of party IDs */
    public static final int NO_PARTY_IDS = 453;

    /** PartyID - Party identifier */
    public static final int PARTY_ID = 448;

    /** PartyIDSource - Source of party ID */
    public static final int PARTY_ID_SOURCE = 447;

    /** PartyRole - Party role */
    public static final int PARTY_ROLE = 452;

    // ========================================================================
    // MISC FIELDS
    // ========================================================================

    /** SettlDate - Settlement date */
    public static final int SETTL_DATE = 64;

    /** SettlType - Settlement type */
    public static final int SETTL_TYPE = 63;

    /** LastCapacity - Last capacity */
    public static final int LAST_CAPACITY = 29;

    /** OrderCapacity - Order capacity */
    public static final int ORDER_CAPACITY = 528;

    /** OrderRestrictions - Order restrictions */
    public static final int ORDER_RESTRICTIONS = 529;

    /** Urgency - Urgency */
    public static final int URGENCY = 61;

    /**
     * Check if a tag is a header field.
     * 
     * @param tag the tag number
     * @return true if it's a header field
     */
    public static boolean isHeaderField(int tag) {
        return tag == BEGIN_STRING
            || tag == BODY_LENGTH
            || tag == MSG_TYPE
            || tag == SENDER_COMP_ID
            || tag == TARGET_COMP_ID
            || tag == ON_BEHALF_OF_COMP_ID
            || tag == DELIVER_TO_COMP_ID
            || tag == SENDER_SUB_ID
            || tag == TARGET_SUB_ID
            || tag == SENDER_LOCATION_ID
            || tag == TARGET_LOCATION_ID
            || tag == MSG_SEQ_NUM
            || tag == SENDING_TIME
            || tag == ORIG_SENDING_TIME
            || tag == POSS_DUP_FLAG
            || tag == POSS_RESEND;
    }

    /**
     * Check if a tag is a trailer field.
     * 
     * @param tag the tag number
     * @return true if it's a trailer field
     */
    public static boolean isTrailerField(int tag) {
        return tag == CHECKSUM
            || tag == SIGNATURE
            || tag == SIGNATURE_LENGTH;
    }

    /**
     * Get the name of a tag.
     * 
     * @param tag the tag number
     * @return the tag name or "Unknown" if not found
     */
    public static String getTagName(int tag) {
        switch (tag) {
            case BEGIN_STRING: return "BeginString";
            case BODY_LENGTH: return "BodyLength";
            case MSG_TYPE: return "MsgType";
            case SENDER_COMP_ID: return "SenderCompID";
            case TARGET_COMP_ID: return "TargetCompID";
            case MSG_SEQ_NUM: return "MsgSeqNum";
            case SENDING_TIME: return "SendingTime";
            case CHECKSUM: return "CheckSum";
            case CL_ORD_ID: return "ClOrdID";
            case ORDER_ID: return "OrderID";
            case EXEC_ID: return "ExecID";
            case ORIG_CL_ORD_ID: return "OrigClOrdID";
            case SYMBOL: return "Symbol";
            case SIDE: return "Side";
            case ORDER_QTY: return "OrderQty";
            case ORD_TYPE: return "OrdType";
            case PRICE: return "Price";
            case STOP_PX: return "StopPx";
            case TIME_IN_FORCE: return "TimeInForce";
            case TRANSACT_TIME: return "TransactTime";
            case ORD_STATUS: return "OrdStatus";
            case EXEC_TYPE: return "ExecType";
            case LAST_QTY: return "LastQty";
            case LAST_PX: return "LastPx";
            case LEAVES_QTY: return "LeavesQty";
            case CUM_QTY: return "CumQty";
            case AVG_PX: return "AvgPx";
            case TEXT: return "Text";
            case HEART_BT_INT: return "HeartBtInt";
            case ENCRYPT_METHOD: return "EncryptMethod";
            case TEST_REQ_ID: return "TestReqID";
            case BEGIN_SEQ_NO: return "BeginSeqNo";
            case END_SEQ_NO: return "EndSeqNo";
            case POSS_DUP_FLAG: return "PossDupFlag";
            case POSS_RESEND: return "PossResend";
            case GAP_FILL_FLAG: return "GapFillFlag";
            case NEW_SEQ_NO: return "NewSeqNo";
            case RESET_SEQ_NUM_FLAG: return "ResetSeqNumFlag";
            case ACCOUNT: return "Account";
            case HANDL_INST: return "HandlInst";
            default: return "Tag" + tag;
        }
    }
}
