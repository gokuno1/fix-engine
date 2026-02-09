package com.fixprotocol.core;

import com.fixprotocol.constants.FixTags;
import com.fixprotocol.constants.MsgType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link FIXMessage}.
 */
@DisplayName("FIXMessage Tests")
class FIXMessageTest {

    private FIXMessage message;

    @BeforeEach
    void setUp() {
        message = new FIXMessage();
    }

    @Nested
    @DisplayName("Field Setting Tests")
    class FieldSettingTests {

        @Test
        @DisplayName("Should set and get string field")
        void shouldSetAndGetStringField() {
            message.setField(FixTags.SYMBOL, "AAPL");
            
            assertThat(message.getField(FixTags.SYMBOL)).isEqualTo("AAPL");
        }

        @Test
        @DisplayName("Should set and get integer field")
        void shouldSetAndGetIntegerField() {
            message.setField(FixTags.ORDER_QTY, 100);
            
            assertThat(message.getFieldAsInt(FixTags.ORDER_QTY)).isEqualTo(100);
        }

        @Test
        @DisplayName("Should set and get double field")
        void shouldSetAndGetDoubleField() {
            message.setField(FixTags.PRICE, 150.50);
            
            assertThat(message.getFieldAsDouble(FixTags.PRICE)).isEqualTo(150.50);
        }

        @Test
        @DisplayName("Should set and get boolean field - true")
        void shouldSetAndGetBooleanFieldTrue() {
            message.setField(FixTags.POSS_DUP_FLAG, true);
            
            assertThat(message.getField(FixTags.POSS_DUP_FLAG)).isEqualTo("Y");
            assertThat(message.getFieldAsBoolean(FixTags.POSS_DUP_FLAG)).isTrue();
        }

        @Test
        @DisplayName("Should set and get boolean field - false")
        void shouldSetAndGetBooleanFieldFalse() {
            message.setField(FixTags.POSS_DUP_FLAG, false);
            
            assertThat(message.getField(FixTags.POSS_DUP_FLAG)).isEqualTo("N");
            assertThat(message.getFieldAsBoolean(FixTags.POSS_DUP_FLAG)).isFalse();
        }

        @Test
        @DisplayName("Should set and get char field")
        void shouldSetAndGetCharField() {
            message.setField(FixTags.SIDE, '1');
            
            assertThat(message.getFieldAsChar(FixTags.SIDE)).isEqualTo('1');
        }

        @Test
        @DisplayName("Should set and get LocalDateTime field")
        void shouldSetAndGetDateTimeField() {
            LocalDateTime now = LocalDateTime.of(2026, 2, 7, 10, 30, 45, 123000000);
            message.setField(FixTags.SENDING_TIME, now);
            
            String value = message.getField(FixTags.SENDING_TIME);
            assertThat(value).isEqualTo("20260207-10:30:45.123");
        }

        @Test
        @DisplayName("Should support method chaining")
        void shouldSupportMethodChaining() {
            FIXMessage result = message
                .setField(FixTags.SYMBOL, "AAPL")
                .setField(FixTags.SIDE, "1")
                .setField(FixTags.ORDER_QTY, 100);
            
            assertThat(result).isSameAs(message);
            assertThat(message.getFieldCount()).isEqualTo(3);
        }

        @Test
        @DisplayName("Should not set null string value")
        void shouldNotSetNullStringValue() {
            message.setField(FixTags.SYMBOL, (String) null);
            
            assertThat(message.hasField(FixTags.SYMBOL)).isFalse();
        }
    }

    @Nested
    @DisplayName("Field Getting Tests")
    class FieldGettingTests {

        @Test
        @DisplayName("Should return null for missing field")
        void shouldReturnNullForMissingField() {
            assertThat(message.getField(FixTags.SYMBOL)).isNull();
        }

        @Test
        @DisplayName("Should return default value for missing field")
        void shouldReturnDefaultForMissingField() {
            assertThat(message.getField(FixTags.SYMBOL, "DEFAULT")).isEqualTo("DEFAULT");
        }

        @Test
        @DisplayName("Should return default int for missing field")
        void shouldReturnDefaultIntForMissingField() {
            assertThat(message.getFieldAsInt(FixTags.ORDER_QTY, 0)).isEqualTo(0);
        }

        @Test
        @DisplayName("Should return default double for missing field")
        void shouldReturnDefaultDoubleForMissingField() {
            assertThat(message.getFieldAsDouble(FixTags.PRICE, 0.0)).isEqualTo(0.0);
        }

        @Test
        @DisplayName("Should throw exception for missing required int field")
        void shouldThrowForMissingRequiredIntField() {
            assertThatThrownBy(() -> message.getFieldAsInt(FixTags.ORDER_QTY))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Field not found");
        }

        @Test
        @DisplayName("Should throw exception for missing required double field")
        void shouldThrowForMissingRequiredDoubleField() {
            assertThatThrownBy(() -> message.getFieldAsDouble(FixTags.PRICE))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Field not found");
        }
    }

    @Nested
    @DisplayName("Convenience Method Tests")
    class ConvenienceMethodTests {

        @Test
        @DisplayName("Should get and set BeginString")
        void shouldGetAndSetBeginString() {
            message.setBeginString("FIX.4.4");
            
            assertThat(message.getBeginString()).isEqualTo("FIX.4.4");
        }

        @Test
        @DisplayName("Should get and set MsgType")
        void shouldGetAndSetMsgType() {
            message.setMsgType(MsgType.NEW_ORDER_SINGLE);
            
            assertThat(message.getMsgType()).isEqualTo("D");
        }

        @Test
        @DisplayName("Should get and set SenderCompID")
        void shouldGetAndSetSenderCompID() {
            message.setSenderCompID("CLIENT");
            
            assertThat(message.getSenderCompID()).isEqualTo("CLIENT");
        }

        @Test
        @DisplayName("Should get and set TargetCompID")
        void shouldGetAndSetTargetCompID() {
            message.setTargetCompID("BROKER");
            
            assertThat(message.getTargetCompID()).isEqualTo("BROKER");
        }

        @Test
        @DisplayName("Should get and set MsgSeqNum")
        void shouldGetAndSetMsgSeqNum() {
            message.setMsgSeqNum(42);
            
            assertThat(message.getMsgSeqNum()).isEqualTo(42);
        }

        @Test
        @DisplayName("Should identify session message")
        void shouldIdentifySessionMessage() {
            message.setMsgType(MsgType.LOGON);
            
            assertThat(message.isSessionMessage()).isTrue();
            assertThat(message.isApplicationMessage()).isFalse();
        }

        @Test
        @DisplayName("Should identify application message")
        void shouldIdentifyApplicationMessage() {
            message.setMsgType(MsgType.NEW_ORDER_SINGLE);
            
            assertThat(message.isSessionMessage()).isFalse();
            assertThat(message.isApplicationMessage()).isTrue();
        }
    }

    @Nested
    @DisplayName("Utility Method Tests")
    class UtilityMethodTests {

        @Test
        @DisplayName("Should check if field exists")
        void shouldCheckFieldExists() {
            message.setField(FixTags.SYMBOL, "AAPL");
            
            assertThat(message.hasField(FixTags.SYMBOL)).isTrue();
            assertThat(message.hasField(FixTags.PRICE)).isFalse();
        }

        @Test
        @DisplayName("Should remove field")
        void shouldRemoveField() {
            message.setField(FixTags.SYMBOL, "AAPL");
            String removed = message.removeField(FixTags.SYMBOL);
            
            assertThat(removed).isEqualTo("AAPL");
            assertThat(message.hasField(FixTags.SYMBOL)).isFalse();
        }

        @Test
        @DisplayName("Should clear all fields")
        void shouldClearAllFields() {
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            message.clear();
            
            assertThat(message.getFieldCount()).isZero();
        }

        @Test
        @DisplayName("Should get all fields")
        void shouldGetAllFields() {
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            
            Map<Integer, String> allFields = message.getAllFields();
            
            assertThat(allFields).hasSize(2);
            assertThat(allFields).containsEntry(FixTags.SYMBOL, "AAPL");
            assertThat(allFields).containsEntry(FixTags.SIDE, "1");
        }

        @Test
        @DisplayName("Should copy message")
        void shouldCopyMessage() {
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            
            FIXMessage copy = message.copy();
            
            assertThat(copy).isNotSameAs(message);
            assertThat(copy.getField(FixTags.SYMBOL)).isEqualTo("AAPL");
            assertThat(copy.getField(FixTags.SIDE)).isEqualTo("1");
            
            // Modify original should not affect copy
            message.setField(FixTags.SYMBOL, "MSFT");
            assertThat(copy.getField(FixTags.SYMBOL)).isEqualTo("AAPL");
        }

        @Test
        @DisplayName("Should reverse route")
        void shouldReverseRoute() {
            message.setSenderCompID("CLIENT");
            message.setTargetCompID("BROKER");
            message.setField(FixTags.SENDER_SUB_ID, "TRADER1");
            message.setField(FixTags.TARGET_SUB_ID, "DESK_A");
            
            FIXMessage reversed = message.reverseRoute();
            
            assertThat(reversed.getSenderCompID()).isEqualTo("BROKER");
            assertThat(reversed.getTargetCompID()).isEqualTo("CLIENT");
            assertThat(reversed.getField(FixTags.SENDER_SUB_ID)).isEqualTo("DESK_A");
            assertThat(reversed.getField(FixTags.TARGET_SUB_ID)).isEqualTo("TRADER1");
        }
    }

    @Nested
    @DisplayName("ToString Tests")
    class ToStringTests {

        @Test
        @DisplayName("Should provide readable toString")
        void shouldProvideReadableToString() {
            message.setMsgType(MsgType.NEW_ORDER_SINGLE);
            message.setSenderCompID("CLIENT");
            message.setTargetCompID("BROKER");
            message.setMsgSeqNum(1);
            
            String str = message.toString();
            
            assertThat(str).contains("New Order - Single");
            assertThat(str).contains("CLIENT");
            assertThat(str).contains("BROKER");
        }

        @Test
        @DisplayName("Should provide detailed toString")
        void shouldProvideDetailedToString() {
            message.setField(FixTags.SYMBOL, "AAPL");
            message.setField(FixTags.SIDE, "1");
            
            String detailed = message.toDetailedString();
            
            assertThat(detailed).contains("55 (Symbol) = AAPL");
            assertThat(detailed).contains("54 (Side) = 1");
        }
    }

    @Nested
    @DisplayName("Equality Tests")
    class EqualityTests {

        @Test
        @DisplayName("Should be equal when same fields")
        void shouldBeEqualWhenSameFields() {
            FIXMessage msg1 = new FIXMessage();
            msg1.setField(FixTags.SYMBOL, "AAPL");
            
            FIXMessage msg2 = new FIXMessage();
            msg2.setField(FixTags.SYMBOL, "AAPL");
            
            assertThat(msg1).isEqualTo(msg2);
            assertThat(msg1.hashCode()).isEqualTo(msg2.hashCode());
        }

        @Test
        @DisplayName("Should not be equal when different fields")
        void shouldNotBeEqualWhenDifferentFields() {
            FIXMessage msg1 = new FIXMessage();
            msg1.setField(FixTags.SYMBOL, "AAPL");
            
            FIXMessage msg2 = new FIXMessage();
            msg2.setField(FixTags.SYMBOL, "MSFT");
            
            assertThat(msg1).isNotEqualTo(msg2);
        }
    }
}
