/**
 * Message persistence and sequence number storage.
 * 
 * <p>This package provides storage mechanisms for FIX session data:</p>
 * 
 * <ul>
 *   <li>{@code MessageStore} - Interface for message storage</li>
 *   <li>{@code InMemoryMessageStore} - In-memory implementation</li>
 *   <li>{@code FileMessageStore} - File-based persistent storage</li>
 * </ul>
 * 
 * <h2>Storage Responsibilities</h2>
 * <ul>
 *   <li><b>Message Storage</b> - Store sent messages for potential resend</li>
 *   <li><b>Sequence Numbers</b> - Track next sender/target sequence numbers</li>
 *   <li><b>Recovery</b> - Retrieve messages for gap fill requests</li>
 * </ul>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * MessageStore store = new InMemoryMessageStore();
 * 
 * // Store a message
 * store.store(1, "8=FIX.4.4|9=70|35=A|...|10=128|");
 * 
 * // Get next sequence number
 * int nextSeqNum = store.getNextSenderSeqNum();
 * 
 * // Retrieve messages for resend
 * List<String> messages = store.getMessages(1, 5);
 * }</pre>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.session.FIXSession
 */
package com.fixprotocol.store;
