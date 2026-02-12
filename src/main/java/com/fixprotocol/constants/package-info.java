/**
 * FIX protocol constants and enumerations.
 * 
 * <p>This package contains all the constants used in FIX 4.4 protocol:</p>
 * 
 * <ul>
 *   <li>{@code FixTags} - Numeric tag constants (e.g., TAG_MSG_TYPE = 35)</li>
 *   <li>{@code MsgType} - Message type values (e.g., NEW_ORDER_SINGLE = "D")</li>
 *   <li>{@code Side} - Order side values (BUY = "1", SELL = "2")</li>
 *   <li>{@code OrdType} - Order type values (MARKET = "1", LIMIT = "2")</li>
 *   <li>{@code OrdStatus} - Order status values (NEW = "0", FILLED = "2")</li>
 *   <li>{@code ExecType} - Execution type values (NEW = "0", TRADE = "F")</li>
 *   <li>{@code TimeInForce} - Time in force values (DAY = "0", GTC = "1")</li>
 * </ul>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * import static com.fixprotocol.constants.FixTags.*;
 * import static com.fixprotocol.constants.MsgType.*;
 * 
 * // Setting message type
 * message.setField(MSG_TYPE, NEW_ORDER_SINGLE);
 * 
 * // Setting order side
 * message.setField(SIDE, Side.BUY.getValue());
 * }</pre>
 * 
 * @since 1.0.0
 */
package com.fixprotocol.constants;
