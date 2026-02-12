package com.fixprotocol.parser;

import com.fixprotocol.constants.MsgType;
import com.fixprotocol.core.FIXMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link MessageFramer}.
 */
@DisplayName("MessageFramer Tests")
class MessageFramerTest {

    private MessageFramer framer;
    private FIXParser parser;

    @BeforeEach
    void setUp() {
        framer = new MessageFramer();
        parser = new FIXParser(true);
    }

    /**
     * Build a valid FIX message with correct checksum (same as FIXParserTest).
     */
    private static String buildValidMessage(String bodyContent, char delimiter) {
        String header = "8=FIX.4.4" + delimiter + "9=" + bodyContent.length() + delimiter;
        String messageWithoutChecksum = header + bodyContent;
        return ChecksumCalculator.appendChecksum(messageWithoutChecksum, delimiter);
    }

    @Nested
    @DisplayName("Single Message Tests")
    class SingleMessageTests {

        @Test
        @DisplayName("Should extract one complete message with pipe delimiter")
        void shouldExtractOneMessagePipe() throws IOException {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            ByteArrayInputStream in = new ByteArrayInputStream(rawMessage.getBytes(StandardCharsets.US_ASCII));

            String framed = framer.readMessage(in);

            assertThat(framed).isEqualTo(rawMessage);
            FIXMessage message = parser.parse(framed);
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
            assertThat(message.getSenderCompID()).isEqualTo("CLIENT");
        }

        @Test
        @DisplayName("Should extract one complete message with SOH delimiter")
        void shouldExtractOneMessageSOH() throws IOException {
            String body = "35=A\u000149=CLIENT\u000156=SERVER\u000134=1\u000152=20260207-10:00:00\u000198=0\u0001108=30\u0001";
            String header = "8=FIX.4.4\u00019=" + body.length() + "\u0001";
            String messageWithoutChecksum = header + body;
            String rawMessage = ChecksumCalculator.appendChecksum(messageWithoutChecksum, '\u0001');
            ByteArrayInputStream in = new ByteArrayInputStream(rawMessage.getBytes(StandardCharsets.US_ASCII));

            String framed = framer.readMessage(in);

            assertThat(framed).isEqualTo(rawMessage);
            FIXMessage message = parser.parse(framed);
            assertThat(message.getMsgType()).isEqualTo(MsgType.LOGON);
        }

        @Test
        @DisplayName("Framed message should parse with existing FIXParser")
        void framedMessageShouldParseWithParser() throws IOException {
            String body = "35=D|49=BUYER|56=SELLER|34=2|52=20260207-10:00:01|11=ORD001|55=AAPL|54=1|38=100|40=2|44=150.50|";
            String rawMessage = buildValidMessage(body, '|');
            ByteArrayInputStream in = new ByteArrayInputStream(rawMessage.getBytes(StandardCharsets.US_ASCII));

            String framed = framer.readMessage(in);
            FIXMessage message = parser.parse(framed);

            assertThat(message.getMsgType()).isEqualTo(MsgType.NEW_ORDER_SINGLE);
            assertThat(message.getField(55)).isEqualTo("AAPL");
            assertThat(message.getFieldAsInt(38)).isEqualTo(100);
        }
    }

    @Nested
    @DisplayName("Multiple Messages Tests")
    class MultipleMessagesTests {

        @Test
        @DisplayName("Should extract two messages from stream")
        void shouldExtractTwoMessages() throws IOException {
            String body1 = "35=A|49=C|56=S|34=1|52=20260207-10:00:00|98=0|108=30|";
            String msg1 = buildValidMessage(body1, '|');
            String body2 = "35=0|49=S|56=C|34=2|52=20260207-10:00:01|";
            String msg2 = buildValidMessage(body2, '|');
            ByteArrayInputStream in = new ByteArrayInputStream((msg1 + msg2).getBytes(StandardCharsets.US_ASCII));

            String first = framer.readMessage(in);
            String second = framer.readMessage(in);

            assertThat(first).isEqualTo(msg1);
            assertThat(second).isEqualTo(msg2);
            assertThat(parser.parse(first).getMsgType()).isEqualTo(MsgType.LOGON);
            assertThat(parser.parse(second).getMsgType()).isEqualTo(MsgType.HEARTBEAT);
        }

        @Test
        @DisplayName("Should return null when stream exhausted and no more data")
        void shouldReturnNullWhenStreamExhausted() throws IOException {
            String body = "35=A|49=C|56=S|34=1|52=20260207-10:00:00|98=0|108=30|";
            String msg = buildValidMessage(body, '|');
            ByteArrayInputStream in = new ByteArrayInputStream(msg.getBytes(StandardCharsets.US_ASCII));

            assertThat(framer.readMessage(in)).isEqualTo(msg);
            assertThat(framer.readMessage(in)).isNull();
        }
    }

    @Nested
    @DisplayName("TryExtractMessage Tests")
    class TryExtractMessageTests {

        @Test
        @DisplayName("Should extract message after append")
        void shouldExtractAfterAppend() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            byte[] bytes = rawMessage.getBytes(StandardCharsets.US_ASCII);

            framer.append(bytes, 0, bytes.length);
            String framed = framer.tryExtractMessage();

            assertThat(framed).isEqualTo(rawMessage);
            assertThat(framer.getBufferedByteCount()).isZero();
        }

        @Test
        @DisplayName("Should return null when buffer has no complete message")
        void shouldReturnNullWhenIncomplete() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            byte[] bytes = rawMessage.getBytes(StandardCharsets.US_ASCII);
            // Append only first half
            framer.append(bytes, 0, bytes.length / 2);

            String framed = framer.tryExtractMessage();

            assertThat(framed).isNull();
        }

        @Test
        @DisplayName("Should extract first message and leave second in buffer")
        void shouldExtractFirstAndLeaveSecond() {
            String body1 = "35=A|49=C|56=S|34=1|52=20260207-10:00:00|98=0|108=30|";
            String msg1 = buildValidMessage(body1, '|');
            String body2 = "35=0|49=S|56=C|34=2|52=20260207-10:00:01|";
            String msg2 = buildValidMessage(body2, '|');
            byte[] all = (msg1 + msg2).getBytes(StandardCharsets.US_ASCII);
            framer.append(all, 0, all.length);

            String first = framer.tryExtractMessage();
            String second = framer.tryExtractMessage();

            assertThat(first).isEqualTo(msg1);
            assertThat(second).isEqualTo(msg2);
        }
    }

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should throw when stream ends with incomplete message")
        void shouldThrowWhenIncompleteMessage() {
            String body = "35=A|49=CLIENT|56=SERVER|34=1|52=20260207-10:00:00|98=0|108=30|";
            String rawMessage = buildValidMessage(body, '|');
            byte[] bytes = rawMessage.getBytes(StandardCharsets.US_ASCII);
            ByteArrayInputStream in = new ByteArrayInputStream(bytes, 0, bytes.length / 2);

            assertThatThrownBy(() -> framer.readMessage(in))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("incomplete");
        }

        @Test
        @DisplayName("Should throw when message does not start with 8=")
        void shouldThrowWhenInvalidPrefix() {
            byte[] garbage = "NOT_FIX_MESSAGE|9=5|35=A|10=123|".getBytes(StandardCharsets.US_ASCII);
            ByteArrayInputStream in = new ByteArrayInputStream(garbage);

            assertThatThrownBy(() -> framer.readMessage(in))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("8=");
        }

        @Test
        @DisplayName("Should throw when BodyLength is not numeric")
        void shouldThrowWhenBodyLengthInvalid() {
            String invalid = "8=FIX.4.4|9=abc|35=A|10=123|";
            ByteArrayInputStream in = new ByteArrayInputStream(invalid.getBytes(StandardCharsets.US_ASCII));

            assertThatThrownBy(() -> framer.readMessage(in))
                .isInstanceOf(FIXParseException.class)
                .hasMessageContaining("BodyLength");
        }
    }

    @Nested
    @DisplayName("Empty Stream Tests")
    class EmptyStreamTests {

        @Test
        @DisplayName("Should return null for empty stream")
        void shouldReturnNullForEmptyStream() throws IOException {
            ByteArrayInputStream in = new ByteArrayInputStream(new byte[0]);

            String result = framer.readMessage(in);

            assertThat(result).isNull();
        }
    }
}
