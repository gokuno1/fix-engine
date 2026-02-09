package com.fixprotocol.parser;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link FIXBuilder}.
 */
@DisplayName("FIXBuilder Tests")
class FIXBuilderTest {

    private FIXBuilder builder;
    private FIXParser parser;

    @BeforeEach
    void setUp() {
        builder = new FIXBuilder("FIX.4.4");
        parser = new FIXParser(true);
    }

    /**
     * Helper to create a minimal valid message.
     */
    private FIXMessage createMinimalMessage(String msgType) {
        FIXMessage message = new FIXMessage();
        message.setMsgType(msgType);
        message.setSenderCompID("SENDER");
        message.setTargetCompID("TARGET");
        message.setMsgSeqNum(1);
        message.setSendingTime(LocalDateTime.of(2026, 2, 7, 10, 0, 0));
        return message;
    }

    @Nested
    @DisplayName("Basic Building Tests")
    class BasicBuildingTests {

        @Test
        @DisplayName("Should build valid Logon message")
        void shouldBuildValidLogonMessage() {
            FIXMessage message = createMinimalMessage(MsgType.LOGON);
            message.setField(FixTags.ENCRYPT_METHOD, 0);
            message.setField(FixTags.HEART_BT_INT, 30);
            
            String rawMessage = builder.build(message, '|');
            
            // Verify structure
            assertThat(rawMessage).startsWith("8=FIX.4.4|9=");
            assertThat(rawMessage).contains("35=A|");
            assertThat(rawMessage).contains("49=SENDER|");
            assertThat(rawMessage).contains("56=TARGET|");
            assertThat(rawMessage).contains("34=1|");
            assertThat(rawMessage).contains("98=0|");
            assertThat(rawMessage).contains("108=30|");
            assertThat(rawMessage).matches(".*10=\\d{3}\\|$");
            
            // Verify checksum is valid
            assertThat(ChecksumCalculator.verify(rawMessage)).isTrue();
        }

        @Test
        @DisplayName("Should build valid New Order Single message")
        void shouldBuildValidNewOrderSingle() {
            FIXMessage message = createMinimalMessage(MsgType.NEW_ORDER_SINGLE);
            message.setField(FixTags.CL_ORD_ID, "ORD001");
            message.setField(FixTags.HANDL_INST, "1");
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            message.setField(FixTags.TRANSACT_TIME, LocalDateTime.of(2026, 2, 7, 10, 0, 0));
            message.setField(FixTags.ORDER_QTY, 100);
            message.setField(FixTags.ORD_TYPE, "2");
            message.setField(FixTags.PRICE, 150.50);
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).contains("35=D|");
            assertThat(rawMessage).contains("11=ORD001|");
            assertThat(rawMessage).contains("55=AAPL|");
            assertThat(rawMessage).contains("54=1|");
            assertThat(rawMessage).contains("38=100|");
            assertThat(rawMessage).contains("40=2|");
            assertThat(rawMessage).contains("44=150.5|");
            
            // Verify checksum
            assertThat(ChecksumCalculator.verify(rawMessage)).isTrue();
        }

        @Test
        @DisplayName("Should build message with SOH delimiter")
        void shouldBuildWithSOHDelimiter() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message, '\u0001');
            
            assertThat(rawMessage).contains("\u0001");
            assertThat(rawMessage).doesNotContain("|");
            assertThat(ChecksumCalculator.verify(rawMessage)).isTrue();
        }

        @Test
        @DisplayName("Should use default SOH delimiter")
        void shouldUseDefaultSOHDelimiter() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message);
            
            assertThat(rawMessage).contains("\u0001");
        }
    }

    @Nested
    @DisplayName("Round Trip Tests")
    class RoundTripTests {

        @Test
        @DisplayName("Should round-trip Logon message")
        void shouldRoundTripLogon() {
            FIXMessage original = createMinimalMessage(MsgType.LOGON);
            original.setField(FixTags.ENCRYPT_METHOD, 0);
            original.setField(FixTags.HEART_BT_INT, 30);
            
            String rawMessage = builder.build(original, '|');
            FIXMessage parsed = parser.parse(rawMessage);
            
            assertThat(parsed.getMsgType()).isEqualTo(original.getMsgType());
            assertThat(parsed.getSenderCompID()).isEqualTo(original.getSenderCompID());
            assertThat(parsed.getTargetCompID()).isEqualTo(original.getTargetCompID());
            assertThat(parsed.getMsgSeqNum()).isEqualTo(original.getMsgSeqNum());
            assertThat(parsed.getField(FixTags.ENCRYPT_METHOD)).isEqualTo("0");
            assertThat(parsed.getField(FixTags.HEART_BT_INT)).isEqualTo("30");
        }

        @Test
        @DisplayName("Should round-trip New Order Single message")
        void shouldRoundTripNewOrderSingle() {
            FIXMessage original = createMinimalMessage(MsgType.NEW_ORDER_SINGLE);
            original.setField(FixTags.CL_ORD_ID, "ORD001");
            original.setField(FixTags.SYMBOL, "AAPL");
            original.setField(FixTags.SIDE, "1");
            original.setField(FixTags.ORDER_QTY, 100);
            original.setField(FixTags.ORD_TYPE, "2");
            original.setField(FixTags.PRICE, 150.50);
            original.setField(FixTags.TRANSACT_TIME, LocalDateTime.of(2026, 2, 7, 10, 0, 0));
            
            String rawMessage = builder.build(original, '|');
            FIXMessage parsed = parser.parse(rawMessage);
            
            assertThat(parsed.getField(FixTags.CL_ORD_ID)).isEqualTo("ORD001");
            assertThat(parsed.getField(FixTags.SYMBOL)).isEqualTo("AAPL");
            assertThat(parsed.getFieldAsInt(FixTags.ORDER_QTY)).isEqualTo(100);
            assertThat(parsed.getFieldAsDouble(FixTags.PRICE)).isEqualTo(150.5);
        }

        @Test
        @DisplayName("Should round-trip Execution Report message")
        void shouldRoundTripExecutionReport() {
            FIXMessage original = createMinimalMessage(MsgType.EXECUTION_REPORT);
            original.setField(FixTags.ORDER_ID, "BRK123");
            original.setField(FixTags.EXEC_ID, "EXEC001");
            original.setField(FixTags.EXEC_TYPE, "F");
            original.setField(FixTags.ORD_STATUS, "2");
            original.setField(FixTags.CL_ORD_ID, "ORD001");
            original.setField(FixTags.SYMBOL, "AAPL");
            original.setField(FixTags.SIDE, "1");
            original.setField(FixTags.ORDER_QTY, 100);
            original.setField(FixTags.LAST_QTY, 100);
            original.setField(FixTags.LAST_PX, 150.45);
            original.setField(FixTags.LEAVES_QTY, 0);
            original.setField(FixTags.CUM_QTY, 100);
            original.setField(FixTags.AVG_PX, 150.45);
            
            String rawMessage = builder.build(original, '|');
            FIXMessage parsed = parser.parse(rawMessage);
            
            assertThat(parsed.getMsgType()).isEqualTo(MsgType.EXECUTION_REPORT);
            assertThat(parsed.getField(FixTags.EXEC_TYPE)).isEqualTo("F");
            assertThat(parsed.getField(FixTags.ORD_STATUS)).isEqualTo("2");
            assertThat(parsed.getFieldAsInt(FixTags.LAST_QTY)).isEqualTo(100);
            assertThat(parsed.getFieldAsDouble(FixTags.LAST_PX)).isEqualTo(150.45);
        }
    }

    @Nested
    @DisplayName("Field Order Tests")
    class FieldOrderTests {

        @Test
        @DisplayName("Should place BeginString first")
        void shouldPlaceBeginStringFirst() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).startsWith("8=FIX.4.4|");
        }

        @Test
        @DisplayName("Should place BodyLength second")
        void shouldPlaceBodyLengthSecond() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).matches("^8=FIX\\.4\\.4\\|9=\\d+\\|.*");
        }

        @Test
        @DisplayName("Should place MsgType third")
        void shouldPlaceMsgTypeThird() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).matches("^8=FIX\\.4\\.4\\|9=\\d+\\|35=0\\|.*");
        }

        @Test
        @DisplayName("Should place CheckSum last")
        void shouldPlaceCheckSumLast() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).matches(".*10=\\d{3}\\|$");
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should throw for null message")
        void shouldThrowForNullMessage() {
            assertThatThrownBy(() -> builder.build(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null");
        }

        @Test
        @DisplayName("Should throw for missing MsgType")
        void shouldThrowForMissingMsgType() {
            FIXMessage message = new FIXMessage();
            message.setSenderCompID("SENDER");
            message.setTargetCompID("TARGET");
            message.setMsgSeqNum(1);
            message.setSendingTime(LocalDateTime.now());
            
            assertThatThrownBy(() -> builder.build(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MsgType");
        }

        @Test
        @DisplayName("Should throw for missing SenderCompID")
        void shouldThrowForMissingSenderCompID() {
            FIXMessage message = new FIXMessage();
            message.setMsgType(MsgType.LOGON);
            message.setTargetCompID("TARGET");
            message.setMsgSeqNum(1);
            message.setSendingTime(LocalDateTime.now());
            
            assertThatThrownBy(() -> builder.build(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SenderCompID");
        }

        @Test
        @DisplayName("Should throw for missing TargetCompID")
        void shouldThrowForMissingTargetCompID() {
            FIXMessage message = new FIXMessage();
            message.setMsgType(MsgType.LOGON);
            message.setSenderCompID("SENDER");
            message.setMsgSeqNum(1);
            message.setSendingTime(LocalDateTime.now());
            
            assertThatThrownBy(() -> builder.build(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("TargetCompID");
        }

        @Test
        @DisplayName("Should throw for missing MsgSeqNum")
        void shouldThrowForMissingMsgSeqNum() {
            FIXMessage message = new FIXMessage();
            message.setMsgType(MsgType.LOGON);
            message.setSenderCompID("SENDER");
            message.setTargetCompID("TARGET");
            message.setSendingTime(LocalDateTime.now());
            
            assertThatThrownBy(() -> builder.build(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("MsgSeqNum");
        }

        @Test
        @DisplayName("Should throw for missing SendingTime")
        void shouldThrowForMissingSendingTime() {
            FIXMessage message = new FIXMessage();
            message.setMsgType(MsgType.LOGON);
            message.setSenderCompID("SENDER");
            message.setTargetCompID("TARGET");
            message.setMsgSeqNum(1);
            
            assertThatThrownBy(() -> builder.build(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SendingTime");
        }
    }

    @Nested
    @DisplayName("Body Length Tests")
    class BodyLengthTests {

        @Test
        @DisplayName("Should calculate correct body length")
        void shouldCalculateCorrectBodyLength() {
            FIXMessage message = createMinimalMessage(MsgType.LOGON);
            message.setField(FixTags.ENCRYPT_METHOD, 0);
            message.setField(FixTags.HEART_BT_INT, 30);
            
            String rawMessage = builder.build(message, '|');
            
            // Parse to get the body length field
            FIXMessage parsed = parser.parse(rawMessage);
            int claimedLength = parsed.getFieldAsInt(FixTags.BODY_LENGTH);
            
            // Manually calculate what body length should be
            int bodyStart = rawMessage.indexOf("|9=") + 1;
            int bodyLengthEnd = rawMessage.indexOf("|", bodyStart) + 1;
            int checksumStart = rawMessage.lastIndexOf("|10=") + 1;
            int actualLength = checksumStart - bodyLengthEnd;
            
            assertThat(claimedLength).isEqualTo(actualLength);
        }
    }

    @Nested
    @DisplayName("Readable Format Tests")
    class ReadableFormatTests {

        @Test
        @DisplayName("Should build readable format with tag names")
        void shouldBuildReadableFormat() {
            FIXMessage message = new FIXMessage();
            message.setField(FixTags.MSG_TYPE, "D");
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            
            String readable = builder.buildReadable(message);
            
            assertThat(readable).contains("35(MsgType)=D");
            assertThat(readable).contains("55(Symbol)=AAPL");
            assertThat(readable).contains("54(Side)=1");
        }

        @Test
        @DisplayName("Should return null string for null message")
        void shouldReturnNullForNullMessage() {
            String readable = builder.buildReadable(null);
            
            assertThat(readable).isEqualTo("null");
        }
    }

    @Nested
    @DisplayName("Default Version Tests")
    class DefaultVersionTests {

        @Test
        @DisplayName("Should use default version when not set in message")
        void shouldUseDefaultVersion() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            // Don't set BeginString explicitly
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).startsWith("8=FIX.4.4|");
        }

        @Test
        @DisplayName("Should use message version when set")
        void shouldUseMessageVersion() {
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            message.setBeginString("FIX.4.2");
            
            String rawMessage = builder.build(message, '|');
            
            assertThat(rawMessage).startsWith("8=FIX.4.2|");
        }

        @Test
        @DisplayName("Should allow custom default version in constructor")
        void shouldAllowCustomDefaultVersion() {
            FIXBuilder customBuilder = new FIXBuilder("FIX.4.2");
            FIXMessage message = createMinimalMessage(MsgType.HEARTBEAT);
            
            String rawMessage = customBuilder.build(message, '|');
            
            assertThat(rawMessage).startsWith("8=FIX.4.2|");
        }
    }
}
