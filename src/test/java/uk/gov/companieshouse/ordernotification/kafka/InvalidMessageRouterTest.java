package uk.gov.companieshouse.ordernotification.kafka;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.springframework.kafka.support.KafkaHeaders.EXCEPTION_MESSAGE;
import static org.springframework.kafka.support.KafkaHeaders.ORIGINAL_OFFSET;
import static org.springframework.kafka.support.KafkaHeaders.ORIGINAL_PARTITION;
import static org.springframework.kafka.support.KafkaHeaders.ORIGINAL_TOPIC;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;

class InvalidMessageRouterTest {

    @BeforeEach
    void initialiseThreadLocalState() {
        new MessageFlags().destroy();
    }

    @AfterEach
    void clearThreadLocalState() {
        new MessageFlags().destroy();
    }

    @Test
    void shouldPreserveRecordWhenMessageIsRetryable() {
        MessageFlags messageFlags = new MessageFlags();
        messageFlags.setRetryable(true);

        InvalidMessageRouter router = new InvalidMessageRouter();
        router.configure(Map.of("message-flags", messageFlags, "invalid-topic", "orders-invalid"));

        ProducerRecord<String, Object> input = new ProducerRecord<>("orders", "key", "value");
        ProducerRecord<String, Object> result = router.onSend(input);

        assertSame(input, result);
        assertFalse(messageFlags.isRetryable());
    }

    @Test
    void shouldRepublishToInvalidTopicWithOriginalHeaders() {
        MessageFlags messageFlags = new MessageFlags();
        InvalidMessageRouter router = new InvalidMessageRouter();
        router.configure(Map.of("message-flags", messageFlags, "invalid-topic", "orders-invalid"));

        ProducerRecord<String, Object> input = new ProducerRecord<>("orders", "key", "value");
        input.headers().add(ORIGINAL_TOPIC, "orders".getBytes(StandardCharsets.UTF_8));
        input.headers().add(ORIGINAL_PARTITION, ByteBuffer.allocate(Integer.BYTES).putInt(2).array());
        input.headers().add(ORIGINAL_OFFSET, ByteBuffer.allocate(Long.BYTES).putLong(42L).array());
        input.headers().add(EXCEPTION_MESSAGE, "boom".getBytes(StandardCharsets.UTF_8));

        ProducerRecord<String, Object> result = router.onSend(input);

        assertEquals("orders-invalid", result.topic());
        assertEquals("key", result.key());
        assertEquals("value", result.value());
        assertArrayEquals("orders".getBytes(StandardCharsets.UTF_8), result.headers().lastHeader(ORIGINAL_TOPIC).value());
        assertArrayEquals(ByteBuffer.allocate(Integer.BYTES).putInt(2).array(),
                result.headers().lastHeader(ORIGINAL_PARTITION).value());
        assertArrayEquals(ByteBuffer.allocate(Long.BYTES).putLong(42L).array(),
                result.headers().lastHeader(ORIGINAL_OFFSET).value());
        assertArrayEquals("boom".getBytes(StandardCharsets.UTF_8),
                result.headers().lastHeader(EXCEPTION_MESSAGE).value());
    }

    @Test
    void shouldRepublishUsingFallbacksWhenPartitionAndOffsetHeadersAreMalformed() {
        MessageFlags messageFlags = new MessageFlags();
        InvalidMessageRouter router = new InvalidMessageRouter();
        router.configure(Map.of("message-flags", messageFlags, "invalid-topic", "orders-invalid"));

        ProducerRecord<String, Object> input = new ProducerRecord<>("orders", "key", "value");
        input.headers().add(ORIGINAL_PARTITION, new byte[]{1, 2, 3});
        input.headers().add(ORIGINAL_OFFSET, new byte[]{1, 2, 3, 4});

        ProducerRecord<String, Object> result = router.onSend(input);

        assertEquals("orders-invalid", result.topic());
        assertEquals("key", result.key());
        assertEquals("value", result.value());
        assertArrayEquals(new byte[]{1, 2, 3}, result.headers().lastHeader(ORIGINAL_PARTITION).value());
        assertArrayEquals(new byte[]{1, 2, 3, 4}, result.headers().lastHeader(ORIGINAL_OFFSET).value());
    }
}
