/**
 * FIX session management.
 * 
 * <p>This package handles the FIX session layer, responsible for:</p>
 * 
 * <ul>
 *   <li>Session identification and configuration</li>
 *   <li>Session state management (Logon, Active, Logout)</li>
 *   <li>Heartbeat monitoring</li>
 *   <li>Sequence number tracking</li>
 *   <li>Gap detection and message recovery</li>
 * </ul>
 * 
 * <h2>Session Lifecycle</h2>
 * <pre>
 *     DISCONNECTED
 *          │
 *          ▼ (TCP Connect)
 *     CONNECTED
 *          │
 *          ▼ (Logon)
 *     LOGON_SENT / LOGON_RECEIVED
 *          │
 *          ▼ (Logon Acknowledged)
 *       ACTIVE
 *          │
 *          ▼ (Logout)
 *     LOGOUT_SENT
 *          │
 *          ▼ (Logout Acknowledged)
 *     DISCONNECTED
 * </pre>
 * 
 * <h2>Key Classes</h2>
 * <ul>
 *   <li>{@code SessionID} - Unique identifier for a FIX session</li>
 *   <li>{@code SessionState} - Enumeration of session states</li>
 *   <li>{@code SessionSettings} - Configuration for a session</li>
 *   <li>{@code FIXSession} - Main session handler</li>
 *   <li>{@code HeartbeatMonitor} - Monitors heartbeat intervals</li>
 * </ul>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.transport
 */
package com.fixprotocol.session;
