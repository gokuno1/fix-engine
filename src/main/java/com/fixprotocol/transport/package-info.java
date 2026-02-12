/**
 * FIX transport layer (TCP/IP networking).
 * 
 * <p>This package handles the network communication for FIX sessions:</p>
 * 
 * <ul>
 *   <li>{@code FIXAcceptor} - Server that accepts incoming FIX connections</li>
 *   <li>{@code FIXInitiator} - Client that initiates FIX connections</li>
 *   <li>{@code FIXConnection} - Wraps a TCP connection (InputStream/OutputStream)</li>
 *   <li>{@code FIXConnectionHandler} - Reads/writes {@link com.fixprotocol.core.FIXMessage} over a connection (framer + parser + builder)</li>
 * </ul>
 * 
 * <h2>Acceptor vs Initiator</h2>
 * <pre>
 * ┌──────────────┐                              ┌──────────────┐
 * │   INITIATOR  │                              │   ACCEPTOR   │
 * │   (Client)   │                              │   (Server)   │
 * ├──────────────┤                              ├──────────────┤
 * │              │ ──── TCP Connect ──────────▶ │              │
 * │              │ ──── Logon (35=A) ─────────▶ │              │
 * │              │ ◀──── Logon (35=A) ───────── │              │
 * │              │                              │              │
 * │              │ ◀───── Messages ───────────▶ │              │
 * └──────────────┘                              └──────────────┘
 * </pre>
 * 
 * <h2>Message Framing</h2>
 * <p>FIX messages are delimited by the SOH character (ASCII 1). The transport
 * layer is responsible for detecting message boundaries in the TCP stream.</p>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.session
 */
package com.fixprotocol.transport;
