/**
 * Core data structures for FIX protocol messages.
 * 
 * <p>This package contains the fundamental building blocks for representing
 * FIX messages:</p>
 * 
 * <ul>
 *   <li>{@code FIXMessage} - The main class representing a complete FIX message</li>
 *   <li>{@code FIXField} - Represents an individual tag-value field</li>
 *   <li>{@code FIXGroup} - Represents repeating groups within messages</li>
 *   <li>{@code FIXVersion} - Enumeration of supported FIX versions</li>
 * </ul>
 * 
 * <h2>FIX Message Structure</h2>
 * <pre>
 * ┌──────────────┬────────────────────────────────┬─────────────────────┐
 * │    HEADER    │            BODY                │       TRAILER       │
 * ├──────────────┼────────────────────────────────┼─────────────────────┤
 * │ BeginString  │ Message-specific fields        │ CheckSum            │
 * │ BodyLength   │ based on MsgType (35)          │                     │
 * │ MsgType      │                                │                     │
 * │ SenderCompID │                                │                     │
 * │ TargetCompID │                                │                     │
 * │ MsgSeqNum    │                                │                     │
 * │ SendingTime  │                                │                     │
 * └──────────────┴────────────────────────────────┴─────────────────────┘
 * </pre>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.parser
 * @see com.fixprotocol.constants
 */
package com.fixprotocol.core;
