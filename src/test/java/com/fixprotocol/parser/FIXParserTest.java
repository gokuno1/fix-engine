package com.fixprotocol.parser;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link FIXParser}.
 */
@DisplayName("FIXParser Tests")
class FIXParserTest {

    private FIXParser parser;
    private FIXParser parserNoValidation;

    @BeforeEach
    void setUp() {
        parser = new FIXParser(true);  // With validation
        parserNoValidation = new FIXParser(false);  // Without validation
    }

    /**
     * Helper method to build a valid FIX message with correct checksum.
     */
    private String buildValidMessage(String bodyContent, char delimiter) {
        String header = "8=FIX.4.4" + delimiter + "9=" + bodyContent.length() + delimiter;
        String messageWithoutChecksum = header + bodyContent;
        return ChecksumCalculator.appendChecksum(messageWithoutChecksum, delimiter);
    }

    @Nested
    @DisplayName("Basic Parsing Tests")
    class BasicParsingTests {

        @Test
        @DisplayName("Should parse valid Logon message with pipe delimiter")
        void shouldParseValidLogonMessage() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getBeginString()).isEqualTo("FIX.4.4");
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
            assertThat(message.getSenderCompID()).isEqualTo("CLIENT");
            assertThat(message.getTargetCompID()).isEqualTo("SERVER");
            assertThat(message.getMsgSeqNum()).isEqualTo(1);
            assertThat(message.getField(FixTags.ENCRYPT_METHOD)).isEqualTo("0");
            assertThat(message.getField(FixTags.HEART_BT_INT)).isEqualTo("30");
        }

        @Test
        @DisplayName("Should parse valid New Order Single message")
        void shouldParseNewOrderSingle() {
            String body = "35=D|49=BUYER|56=SELLER|34=2|52=20260207-10:00:01|" +
                         "11=ORD001|21=1|55=AAPL|54=1|60=20260207-10:00:01|38=100|40=2|44=150.50|59=0|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getMsgType()).isEqualTo(MsgType.NEW_ORDER_SINGLE);
            assertThat(message.getField(FixTags.CL_ORD_ID)).isEqualTo("ORD001");
            assertThat(message.getField(FixTags.SYMBOL)).isEqualTo("AAPL");
            assertThat(message.getField(FixTags.SIDE)).isEqualTo("1");
            assertThat(message.getFieldAsInt(FixTags.ORDER_QTY)).isEqualTo(100);
            assertThat(message.getField(FixTags.ORD_TYPE)).isEqualTo("2");
            assertThat(message.getFieldAsDouble(FixTags.PRICE)).isEqualTo(150.50);
        }

        @Test
        @DisplayName("Should parse Execution Report message")
        void shouldParseExecutionReport() {
            String body = "35=8|49=BROKER|56=CLIENT|34=2|52=20260207-10:00:02|" +
                         "37=BRK123|17=EXEC001|150=F|39=2|11=ORD001|55=AAPL|54=1|" +
                         "38=100|44=150.50|32=100|31=150.45|14=100|6=150.45|151=0|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getMsgType()).isEqualTo(MsgType.EXECUTION_REPORT);
            assertThat(message.getField(FixTags.ORDER_ID)).isEqualTo("BRK123");
            assertThat(message.getField(FixTags.EXEC_ID)).isEqualTo("EXEC001");
            assertThat(message.getField(FixTags.EXEC_TYPE)).isEqualTo("F");
            assertThat(message.getField(FixTags.ORD_STATUS)).isEqualTo("2");
            assertThat(message.getFieldAsInt(FixTags.LAST_QTY)).isEqualTo(100);
            assertThat(message.getFieldAsDouble(FixTags.LAST_PX)).isEqualTo(150.45);
        }

        @Test
        @DisplayName("Should parse message with SOH delimiter")
        void shouldParseWithSOHDelimiter() {
            String body = "35=A\u000149=CLIENT\u000156=SERVER\u000134=1\u000152=20260207-10:00:00\u000198=0\u0001108=30\u0001";
            String header = "8=FIX.4.4\u00019=" + body.length() + "\u0001";
            String messageWithoutChecksum = header + body;
            String rawMessage = ChecksumCalculator.appendChecksum(messageWithoutChecksum, '\u0001');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
            assertThat(message.getSenderCompID()).isEqualTo("CLIENT");
        }

        @Test
        @DisplayName("Should parse from byte array")
        void shouldParseFromByteArray() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            byte[] bytes = rawMessage.getBytes();
            
            FIXMessage message = parser.parse(bytes);
            
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should reject message with invalid checksum")
        void shouldRejectInvalidChecksum() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|10=999|";
            
            assertThatThrownBy(() -> parser.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("checksum");
        }

        @Test
        @DisplayName("Should reject message without BeginString")
        void shouldRejectWithoutBeginString() {
            String rawMessage = "9=70|35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|10=123|";
            
            assertThatThrownBy(() -> parser.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("BeginString");
        }

        @Test
        @DisplayName("Should reject message without MsgType")
        void shouldRejectWithoutMsgType() {
            String rawMessage = "8=FIX.4.4|9=50|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|10=123|";
            
            assertThatThrownBy(() -> parser.parse(rawMessage))
                .isInstanceOf(FIXParseException.class);
        }

        @Test
        @DisplayName("Should reject message without CheckSum")
        void shouldRejectWithoutCheckSum() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|";
            
            assertThatThrownBy(() -> parser.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("CheckSum");
        }

        @Test
        @DisplayName("Should reject message with wrong field order - BeginString not first")
        void shouldRejectWrongFieldOrderBeginString() {
            String rawMessage = "35=A|8=FIX.4.4|9=70|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|10=123|";
            
            assertThatThrownBy(() -> parser.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("first");
        }

        @Test
        @DisplayName("Should parse without validation when disabled")
        void shouldParseWithoutValidation() {
            // This message has wrong checksum but should parse with validation disabled
            String rawMessage = "8=FIX.4.4|9=10|35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|10=000|";
            
            FIXMessage message = parserNoValidation.parse(rawMessage);
            
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should throw for null input")
        void shouldThrowForNullInput() {
            assertThatThrownBy(() -> parser.parse((String) null))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("null or empty");
        }

        @Test
        @DisplayName("Should throw for empty input")
        void shouldThrowForEmptyInput() {
            assertThatThrownBy(() -> parser.parse(""))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("null or empty");
        }

        @Test
        @DisplayName("Should throw for malformed field")
        void shouldThrowForMalformedField() {
            String rawMessage = "8=FIX.4.4|9=10|35A|10=123|"; // Missing '=' in 35A
            
            assertThatThrownBy(() -> parserNoValidation.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("missing '='");
        }

        @Test
        @DisplayName("Should throw for invalid tag number")
        void shouldThrowForInvalidTagNumber() {
            String rawMessage = "8=FIX.4.4|9=10|abc=A|10=123|"; // 'abc' is not a valid tag
            
            assertThatThrownBy(() -> parserNoValidation.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("Invalid tag");
        }

        @Test
        @DisplayName("Should throw for too few fields")
        void shouldThrowForTooFewFields() {
            String rawMessage = "8=FIX.4.4|9=5|";
            
            assertThatThrownBy(() -> parserNoValidation.parse(rawMessage))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("too few fields");
        }
    }

    @Nested
    @DisplayName("Extract Field Tests")
    class ExtractFieldTests {

        @Test
        @DisplayName("Should extract field from message")
        void shouldExtractField() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|49=CLIENT|56=SERVER|10=123|";
            
            String msgType = parser.extractField(rawMessage, FixTags.MSG_TYPE);
            String sender = parser.extractField(rawMessage, FixTags.SENDER_COMP_ID);
            
            assertThat(msgType).isEqualTo("A");
            assertThat(sender).isEqualTo("CLIENT");
        }

        @Test
        @DisplayName("Should return null for missing field")
        void shouldReturnNullForMissingField() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|10=123|";
            
            String value = parser.extractField(rawMessage, FixTags.SYMBOL);
            
            assertThat(value).isNull();
        }

        @Test
        @DisplayName("Should extract first field correctly")
        void shouldExtractFirstField() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|10=123|";
            
            String beginString = parser.extractField(rawMessage, FixTags.BEGIN_STRING);
            
            assertThat(beginString).isEqualTo("FIX.4.4");
        }
    }

    @Nested
    @DisplayName("Message Type Check Tests")
    class MessageTypeCheckTests {

        @Test
        @DisplayName("Should identify message type")
        void shouldIdentifyMessageType() {
            String rawMessage = "8=FIX.4.4|9=70|35=A|49=CLIENT|56=SERVER|10=123|";
            
            assertThat(parser.isMessageType(rawMessage, MsgType.LOGON)).isTrue();
            assertThat(parser.isMessageType(rawMessage, MsgType.LOGOUT)).isFalse();
        }
    }

    @Nested
    @DisplayName("Edge Case Tests")
    class EdgeCaseTests {

        @Test
        @DisplayName("Should handle field value containing equals sign")
        void shouldHandleValueWithEquals() {
            // The Text field might contain '=' characters
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|58=Error=InvalidOrder|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getField(FixTags.TEXT)).isEqualTo("Error=InvalidOrder");
        }

        @Test
        @DisplayName("Should handle empty field value")
        void shouldHandleEmptyFieldValue() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|58=|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getField(FixTags.TEXT)).isEmpty();
        }

        @Test
        @DisplayName("Should handle large sequence numbers")
        void shouldHandleLargeSeqNum() {
            String body = "35=A|49=CLIENT|56=SERVER|34=999999999|52=20260207-10:00:00|";
            String rawMessage = buildValidMessage(body, '|');
            
            FIXMessage message = parser.parse(rawMessage);
            
            assertThat(message.getMsgSeqNum()).isEqualTo(999999999);
        }
    }
}
