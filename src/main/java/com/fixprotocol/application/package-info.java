/**
 * FIX application layer interfaces and implementations.
 * 
 * <p>This package provides the application layer abstraction for FIX:</p>
 * 
 * <ul>
 *   <li>{@code FIXApplication} - Interface for business logic callbacks</li>
 *   <li>{@code MessageCracker} - Utility for routing messages by type</li>
 *   <li>{@code ApplicationException} - Exception for application errors</li>
 * </ul>
 * 
 * <h2>FIXApplication Interface</h2>
 * <p>The FIXApplication interface defines callbacks for FIX session events:</p>
 * <pre>{@code
 * public interface FIXApplication {
 *     void onCreate(SessionID sessionId);
 *     void onLogon(SessionID sessionId);
 *     void onLogout(SessionID sessionId);
 *     void fromAdmin(FIXMessage message, SessionID sessionId);
 *     void fromApp(FIXMessage message, SessionID sessionId);
 *     void toAdmin(FIXMessage message, SessionID sessionId);
 *     void toApp(FIXMessage message, SessionID sessionId);
 * }
 * }</pre>
 * 
 * <h2>Implementation Example</h2>
 * <pre>{@code
 * public class TradingApplication implements FIXApplication {
 *     
 *     @Override
 *     public void fromApp(FIXMessage message, SessionID sessionId) {
 *         String msgType = message.getMsgType();
 *         
 *         if (MsgType.EXECUTION_REPORT.equals(msgType)) {
 *             handleExecutionReport(message);
 *         } else if (MsgType.ORDER_CANCEL_REJECT.equals(msgType)) {
 *             handleCancelReject(message);
 *         }
 *     }
 *     
 *     private void handleExecutionReport(FIXMessage message) {
 *         // Process execution report
 *     }
 * }
 * }</pre>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.session.FIXSession
 */
package com.fixprotocol.application;
