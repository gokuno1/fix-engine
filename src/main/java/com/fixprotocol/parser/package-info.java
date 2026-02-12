/**
 * FIX message parsing and building utilities.
 * 
 * <p>This package provides functionality for:</p>
 * 
 * <ul>
 *   <li>{@code FIXParser} - Parsing raw FIX strings into FIXMessage objects</li>
 *   <li>{@code FIXBuilder} - Building raw FIX strings from FIXMessage objects</li>
 *   <li>{@code MessageFramer} - Extracting complete FIX messages from a byte stream (e.g. TCP)</li>
 *   <li>{@code ChecksumCalculator} - Calculating and validating FIX checksums</li>
 *   <li>{@code FIXParseException} - Exception for parsing errors</li>
 * </ul>
 * 
 * <h2>Parsing Example</h2>
 * <pre>{@code
 * FIXParser parser = new FIXParser();
 * 
 * String rawMessage = "8=FIX.4.4|9=70|35=A|49=SENDER|56=TARGET|...|10=128|";
 * FIXMessage message = parser.parse(rawMessage);
 * 
 * String msgType = message.getMsgType();  // Returns "A" (Logon)
 * }</pre>
 * 
 * <h2>Building Example</h2>
 * <pre>{@code
 * FIXBuilder builder = new FIXBuilder("FIX.4.4");
 * 
 * FIXMessage message = new FIXMessage();
 * message.setField(FixTags.MSG_TYPE, MsgType.LOGON);
 * message.setField(FixTags.SENDER_COMP_ID, "SENDER");
 * message.setField(FixTags.TARGET_COMP_ID, "TARGET");
 * // ... more fields
 * 
 * String rawMessage = builder.build(message);
 * }</pre>
 * 
 * <h2>Checksum Calculation</h2>
 * <p>The checksum is calculated as:</p>
 * <pre>
 * Checksum = (Sum of ASCII values of all bytes before Tag 10) MOD 256
 * </pre>
 * <p>The result is formatted as a 3-digit zero-padded string (e.g., "128", "005").</p>
 * 
 * @since 1.0.0
 * @see com.fixprotocol.core.FIXMessage
 */
package com.fixprotocol.parser;
