package uk.gov.companieshouse.ordernotification.serdes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import uk.gov.companieshouse.ordernotification.exception.InvalidPayloadException;

class KafkaPayloadDeserialiserTest {

    @Test
    void shouldRejectNullPayloadWithExplicitTombstoneMessage() {
        try (KafkaPayloadDeserialiser deserialiser = new KafkaPayloadDeserialiser()) {
            InvalidPayloadException exception = assertThrows(
                    InvalidPayloadException.class,
                    () -> deserialiser.deserialize("order-received", null));

            assertEquals("Invalid payload: null record value (tombstone) received on topic: [order-received]",
                    exception.getMessage());
        }
    }

    @Test
    void shouldNotLeakPayloadContentsInInvalidPayloadExceptionMessage() {
        byte[] payload = "recipient@example.com Jane Doe 01234567".getBytes(StandardCharsets.UTF_8);
        try (KafkaPayloadDeserialiser deserialiser = new KafkaPayloadDeserialiser()) {
            InvalidPayloadException exception = assertThrows(
                    InvalidPayloadException.class,
                    () -> deserialiser.deserialize("order-received", payload));

            String message = exception.getMessage();
            assertFalse(message.contains("recipient@example.com"));
            assertFalse(message.contains("Jane Doe"));
            assertFalse(message.contains("01234567"));
        }
    }
}
