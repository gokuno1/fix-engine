package com.fixprotocol.parser;

import java.nio.charset.StandardCharsets;

/**
 * Utility class for FIX checksum calculation and validation.
 * 
 * <p>The FIX checksum (Tag 10) is calculated as:</p>
 * <pre>
 * Checksum = (Sum of ASCII values of all bytes before Tag 10) MOD 256
 * </pre>
 * 
 * <p>The result is formatted as a 3-digit zero-padded string (e.g., "128", "005").</p>
 * 
 * <h2>Algorithm</h2>
 * <ol>
 *   <li>Take all characters/bytes before "10="</li>
 *   <li>Sum their ASCII values (including SOH delimiters)</li>
 *   <li>Apply modulo 256</li>
 *   <li>Format as 3-digit string with leading zeros</li>
 * </ol>
 * 
 * <h2>Example</h2>
 * <pre>{@code
 * String messageWithoutChecksum = "8=FIX.4.4\u00019=5\u000135=A\u0001";
 * String checksum = ChecksumCalculator.calculate(messageWithoutChecksum);
 * // checksum = "180"
 * 
 * String fullMessage = messageWithoutChecksum + "10=" + checksum + "\u0001";
 * boolean valid = ChecksumCalculator.verify(fullMessage);
 * // valid = true
 * }</pre>
 * 
 * @since 1.0.0
 */
public final class ChecksumCalculator {

    /** SOH (Start of Header) character - FIX field delimiter */
    public static final char SOH = '\u0001';

    /** Pipe character - alternative delimiter for testing */
    public static final char PIPE = '|';

    private ChecksumCalculator() {
        // Prevent instantiation - utility class
    }

    /**
     * Calculates the checksum for a FIX message string.
     * 
     * <p>The input should be the complete message content BEFORE the checksum field,
     * including the trailing SOH delimiter.</p>
     * 
     * @param messageContent the message content to calculate checksum for
     * @return the checksum as a 3-digit zero-padded string
     * @throws IllegalArgumentException if messageContent is null or empty
     */
    public static String calculate(String messageContent) {
        if (messageContent == null || messageContent.isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be null or empty");
        }

        byte[] bytes = messageContent.getBytes(StandardCharsets.US_ASCII);
        return calculate(bytes);
    }

    /**
     * Calculates the checksum for a byte array.
     * 
     * @param bytes the bytes to calculate checksum for
     * @return the checksum as a 3-digit zero-padded string
     * @throws IllegalArgumentException if bytes is null or empty
     */
    public static String calculate(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Bytes cannot be null or empty");
        }

        int sum = sumBytes(bytes);
        return formatChecksum(sum);
    }

    /**
     * Verifies the checksum of a complete FIX message.
     * 
     * <p>The message must include the checksum field (Tag 10).</p>
     * 
     * @param message the complete FIX message with checksum
     * @return true if the checksum is valid
     * @throws FIXParseException if the message format is invalid
     */
    public static boolean verify(String message) {
        if (message == null || message.isEmpty()) {
            return false;
        }

        // Find the checksum field
        int checksumStart = findChecksumStart(message);
        if (checksumStart < 0) {
            throw new FIXParseException("Checksum field (Tag 10) not found", message);
        }

        // Extract the expected checksum value
        String expectedChecksum = extractChecksumValue(message, checksumStart);
        if (expectedChecksum == null || expectedChecksum.length() != 3) {
            throw new FIXParseException("Invalid checksum format: " + expectedChecksum, message);
        }

        // Calculate checksum on everything before "10="
        String contentBeforeChecksum = message.substring(0, checksumStart);
        String calculatedChecksum = calculate(contentBeforeChecksum);

        return expectedChecksum.equals(calculatedChecksum);
    }

    /**
     * Extracts the checksum value from a complete FIX message.
     * 
     * @param message the complete FIX message
     * @return the checksum value (3 characters), or null if not found
     */
    public static String extractChecksum(String message) {
        if (message == null || message.isEmpty()) {
            return null;
        }

        int checksumStart = findChecksumStart(message);
        if (checksumStart < 0) {
            return null;
        }

        return extractChecksumValue(message, checksumStart);
    }

    /**
     * Calculates and appends the checksum to a message.
     * 
     * <p>The input should be the complete message WITHOUT the checksum field.
     * The method will append "10=XXX" followed by the delimiter.</p>
     * 
     * @param messageWithoutChecksum the message without checksum
     * @param delimiter the field delimiter to use (SOH or PIPE)
     * @return the complete message with checksum
     */
    public static String appendChecksum(String messageWithoutChecksum, char delimiter) {
        if (messageWithoutChecksum == null || messageWithoutChecksum.isEmpty()) {
            throw new IllegalArgumentException("Message cannot be null or empty");
        }

        // Ensure the message ends with a delimiter
        String content = messageWithoutChecksum;
        if (content.charAt(content.length() - 1) != delimiter) {
            content = content + delimiter;
        }

        String checksum = calculate(content);
        return content + "10=" + checksum + delimiter;
    }

    /**
     * Calculates and appends the checksum using SOH delimiter.
     * 
     * @param messageWithoutChecksum the message without checksum
     * @return the complete message with checksum
     */
    public static String appendChecksum(String messageWithoutChecksum) {
        return appendChecksum(messageWithoutChecksum, SOH);
    }

    // ========================================================================
    // PRIVATE HELPER METHODS
    // ========================================================================

    /**
     * Sums the byte values.
     * 
     * @param bytes the bytes to sum
     * @return the sum
     */
    private static int sumBytes(byte[] bytes) {
        int sum = 0;
        for (byte b : bytes) {
            // Use unsigned value (bytes in Java are signed)
            sum += (b & 0xFF);
        }
        return sum;
    }

    /**
     * Formats the checksum as a 3-digit zero-padded string.
     * 
     * @param sum the checksum sum
     * @return formatted checksum
     */
    private static String formatChecksum(int sum) {
        int checksum = sum % 256;
        return String.format("%03d", checksum);
    }

    /**
     * Finds the start position of the checksum field.
     * Handles both SOH and PIPE delimiters.
     * 
     * @param message the message to search
     * @return the position of "10=", or -1 if not found
     */
    private static int findChecksumStart(String message) {
        // Look for SOH delimiter + "10="
        int pos = message.lastIndexOf(SOH + "10=");
        if (pos >= 0) {
            return pos + 1; // Return position of "10="
        }

        // Look for PIPE delimiter + "10="
        pos = message.lastIndexOf(PIPE + "10=");
        if (pos >= 0) {
            return pos + 1;
        }

        // Check if message starts with "10=" (unlikely but possible)
        if (message.startsWith("10=")) {
            return 0;
        }

        return -1;
    }

    /**
     * Extracts the checksum value starting from the given position.
     * 
     * @param message the message
     * @param checksumStart the position of "10="
     * @return the checksum value (3 characters)
     */
    private static String extractChecksumValue(String message, int checksumStart) {
        // Skip "10="
        int valueStart = checksumStart + 3;
        if (valueStart >= message.length()) {
            return null;
        }

        // Find the end of the value (SOH, PIPE, or end of string)
        int valueEnd = valueStart;
        while (valueEnd < message.length()) {
            char c = message.charAt(valueEnd);
            if (c == SOH || c == PIPE) {
                break;
            }
            valueEnd++;
        }

        if (valueEnd <= valueStart) {
            return null;
        }

        return message.substring(valueStart, valueEnd);
    }

    /**
     * Validates that a checksum string is in the correct format.
     * 
     * @param checksum the checksum to validate
     * @return true if the format is valid (3 digits)
     */
    public static boolean isValidFormat(String checksum) {
        if (checksum == null || checksum.length() != 3) {
            return false;
        }
        for (char c : checksum.toCharArray()) {
            if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }
}
