package com.fixprotocol.parser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link ChecksumCalculator}.
 */
@DisplayName("ChecksumCalculator Tests")
class ChecksumCalculatorTest {

    @Nested
    @DisplayName("Calculate Tests")
    class CalculateTests {

        @Test
        @DisplayName("Should calculate checksum for simple message")
        void shouldCalculateChecksumForSimpleMessage() {
            // Simple test case
            String content = "8=FIX.4.4|9=5|35=A|";
            String checksum = ChecksumCalculator.calculate(content);
            
            // Manually verify: sum ASCII values mod 256, format as 3 digits
            assertThat(checksum).hasSize(3);
            assertThat(checksum).matches("\\d{3}");
        }

        @Test
        @DisplayName("Should format checksum with leading zeros")
        void shouldFormatWithLeadingZeros() {
            // Create a message that results in small checksum
            String content = "a"; // ASCII 97, mod 256 = 97 -> "097"
            String checksum = ChecksumCalculator.calculate(content);
            
            assertThat(checksum).isEqualTo("097");
        }

        @Test
        @DisplayName("Should handle SOH delimiter")
        void shouldHandleSOHDelimiter() {
            String content = "8=FIX.4.4\u00019=5\u000135=A\u0001";
            String checksum = ChecksumCalculator.calculate(content);
            
            assertThat(checksum).hasSize(3);
        }

        @Test
        @DisplayName("Should throw for null input")
        void shouldThrowForNullInput() {
            assertThatThrownBy(() -> ChecksumCalculator.calculate((String) null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null or empty");
        }

        @Test
        @DisplayName("Should throw for empty input")
        void shouldThrowForEmptyInput() {
            assertThatThrownBy(() -> ChecksumCalculator.calculate(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null or empty");
        }

        @Test
        @DisplayName("Should calculate from byte array")
        void shouldCalculateFromByteArray() {
            byte[] bytes = "8=FIX.4.4|".getBytes();
            String checksum = ChecksumCalculator.calculate(bytes);
            
            assertThat(checksum).hasSize(3);
        }
    }

    @Nested
    @DisplayName("Verify Tests")
    class VerifyTests {

        @Test
        @DisplayName("Should verify valid checksum with pipe delimiter")
        void shouldVerifyValidChecksumPipe() {
            // Build a valid message
            String content = "8=FIX.4.4|9=5|35=A|";
            String checksum = ChecksumCalculator.calculate(content);
            String fullMessage = content + "10=" + checksum + "|";
            
            boolean valid = ChecksumCalculator.verify(fullMessage);
            
            assertThat(valid).isTrue();
        }

        @Test
        @DisplayName("Should verify valid checksum with SOH delimiter")
        void shouldVerifyValidChecksumSOH() {
            String content = "8=FIX.4.4\u00019=5\u000135=A\u0001";
            String checksum = ChecksumCalculator.calculate(content);
            String fullMessage = content + "10=" + checksum + "\u0001";
            
            boolean valid = ChecksumCalculator.verify(fullMessage);
            
            assertThat(valid).isTrue();
        }

        @Test
        @DisplayName("Should detect invalid checksum")
        void shouldDetectInvalidChecksum() {
            String content = "8=FIX.4.4|9=5|35=A|";
            String fullMessage = content + "10=999|"; // Wrong checksum
            
            boolean valid = ChecksumCalculator.verify(fullMessage);
            
            assertThat(valid).isFalse();
        }

        @Test
        @DisplayName("Should throw for missing checksum field")
        void shouldThrowForMissingChecksum() {
            String messageWithoutChecksum = "8=FIX.4.4|9=5|35=A|";
            
            assertThatThrownBy(() -> ChecksumCalculator.verify(messageWithoutChecksum))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("Tag 10");
        }

        @Test
        @DisplayName("Should return false for null input")
        void shouldReturnFalseForNullInput() {
            assertThat(ChecksumCalculator.verify(null)).isFalse();
        }

        @Test
        @DisplayName("Should return false for empty input")
        void shouldReturnFalseForEmptyInput() {
            assertThat(ChecksumCalculator.verify("")).isFalse();
        }
    }

    @Nested
    @DisplayName("Extract Checksum Tests")
    class ExtractChecksumTests {

        @Test
        @DisplayName("Should extract checksum from message")
        void shouldExtractChecksum() {
            String message = "8=FIX.4.4|9=5|35=A|10=123|";
            
            String checksum = ChecksumCalculator.extractChecksum(message);
            
            assertThat(checksum).isEqualTo("123");
        }

        @Test
        @DisplayName("Should extract checksum with SOH delimiter")
        void shouldExtractChecksumSOH() {
            String message = "8=FIX.4.4\u00019=5\u000135=A\u000110=123\u0001";
            
            String checksum = ChecksumCalculator.extractChecksum(message);
            
            assertThat(checksum).isEqualTo("123");
        }

        @Test
        @DisplayName("Should return null when checksum not found")
        void shouldReturnNullWhenNotFound() {
            String message = "8=FIX.4.4|9=5|35=A|";
            
            String checksum = ChecksumCalculator.extractChecksum(message);
            
            assertThat(checksum).isNull();
        }

        @Test
        @DisplayName("Should return null for null input")
        void shouldReturnNullForNullInput() {
            assertThat(ChecksumCalculator.extractChecksum(null)).isNull();
        }
    }

    @Nested
    @DisplayName("Append Checksum Tests")
    class AppendChecksumTests {

        @Test
        @DisplayName("Should append checksum with pipe delimiter")
        void shouldAppendChecksumPipe() {
            String content = "8=FIX.4.4|9=5|35=A|";
            
            String result = ChecksumCalculator.appendChecksum(content, '|');
            
            assertThat(result).startsWith(content);
            assertThat(result).contains("10=");
            assertThat(result).endsWith("|");
            
            // Verify the checksum is correct
            assertThat(ChecksumCalculator.verify(result)).isTrue();
        }

        @Test
        @DisplayName("Should append checksum with SOH delimiter")
        void shouldAppendChecksumSOH() {
            String content = "8=FIX.4.4\u00019=5\u000135=A\u0001";
            
            String result = ChecksumCalculator.appendChecksum(content, '\u0001');
            
            assertThat(ChecksumCalculator.verify(result)).isTrue();
        }

        @Test
        @DisplayName("Should add trailing delimiter if missing")
        void shouldAddTrailingDelimiterIfMissing() {
            String content = "8=FIX.4.4|9=5|35=A"; // No trailing delimiter
            
            String result = ChecksumCalculator.appendChecksum(content, '|');
            
            // Should have added delimiter before checksum field
            assertThat(ChecksumCalculator.verify(result)).isTrue();
        }

        @Test
        @DisplayName("Should use default SOH delimiter")
        void shouldUseDefaultSOHDelimiter() {
            String content = "8=FIX.4.4\u00019=5\u000135=A\u0001";
            
            String result = ChecksumCalculator.appendChecksum(content);
            
            assertThat(result).contains("\u0001" + "10=");
        }
    }

    @Nested
    @DisplayName("Format Validation Tests")
    class FormatValidationTests {

        @ParameterizedTest
        @CsvSource({
            "000, true",
            "001, true",
            "123, true",
            "255, true",
            "999, true",
            "12, false",
            "1234, false",
            "abc, false",
            "12a, false",
            "'', false"
        })
        @DisplayName("Should validate checksum format")
        void shouldValidateChecksumFormat(String checksum, boolean expected) {
            assertThat(ChecksumCalculator.isValidFormat(checksum)).isEqualTo(expected);
        }

        @Test
        @DisplayName("Should return false for null checksum format")
        void shouldReturnFalseForNullFormat() {
            assertThat(ChecksumCalculator.isValidFormat(null)).isFalse();
        }
    }

    @Nested
    @DisplayName("Known Checksum Tests")
    class KnownChecksumTests {

        @Test
        @DisplayName("Should calculate known checksum for Logon message")
        void shouldCalculateKnownChecksum() {
            // This is a real-world example pattern
            // We build a message and verify the round-trip works
            String bodyContent = "35=A|49=SENDER|56=TARGET|34=1|52=20260207-10:00:00|98=0|108=30|";
            String header = "8=FIX.4.4|9=" + bodyContent.length() + "|";
            String messageWithoutChecksum = header + bodyContent;
            
            String checksum = ChecksumCalculator.calculate(messageWithoutChecksum);
            String fullMessage = messageWithoutChecksum + "10=" + checksum + "|";
            
            // Verify round-trip
            assertThat(ChecksumCalculator.verify(fullMessage)).isTrue();
            assertThat(ChecksumCalculator.extractChecksum(fullMessage)).isEqualTo(checksum);
        }
    }
}
