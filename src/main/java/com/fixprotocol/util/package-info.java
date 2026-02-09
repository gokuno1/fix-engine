/**
 * Utility classes for FIX protocol operations.
 * 
 * <p>This package contains helper utilities:</p>
 * 
 * <ul>
 *   <li>{@code DateTimeUtil} - FIX timestamp formatting and parsing</li>
 *   <li>{@code StringUtil} - String manipulation utilities</li>
 * </ul>
 * 
 * <h2>FIX Timestamp Format</h2>
 * <p>FIX uses UTC timestamps in the format:</p>
 * <pre>
 * YYYYMMDD-HH:MM:SS              (seconds precision)
 * YYYYMMDD-HH:MM:SS.sss          (milliseconds precision)
 * YYYYMMDD-HH:MM:SS.ssssss       (microseconds precision)
 * 
 * Example: 20260206-14:30:45.123
 * </pre>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * // Format current time as FIX timestamp
 * String timestamp = DateTimeUtil.formatFIXTimestamp(LocalDateTime.now());
 * // Output: "20260206-14:30:45.123"
 * 
 * // Parse FIX timestamp
 * LocalDateTime dateTime = DateTimeUtil.parseFIXTimestamp("20260206-14:30:45.123");
 * }</pre>
 * 
 * @since 1.0.0
 */
package com.fixprotocol.util;
