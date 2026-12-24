package uk.gov.companieshouse.ordernotification.kafka;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MessageFlagsTest {

    @AfterEach
    void clearThreadLocalState() {
        new MessageFlags().destroy();
    }

    @Test
    void shouldDefaultToNotRetryableWhenUnset() {
        MessageFlags messageFlags = new MessageFlags();
        messageFlags.destroy();

        assertFalse(messageFlags.isRetryable());
    }

    @Test
    void shouldReturnTrueWhenRetryableSetTrue() {
        MessageFlags messageFlags = new MessageFlags();
        messageFlags.setRetryable(true);

        assertTrue(messageFlags.isRetryable());
    }

    @Test
    void shouldReturnFalseWhenRetryableSetFalse() {
        MessageFlags messageFlags = new MessageFlags();
        messageFlags.setRetryable(false);

        assertFalse(messageFlags.isRetryable());
    }

    @Test
    void shouldClearRetryableFlagOnDestroy() {
        MessageFlags messageFlags = new MessageFlags();
        messageFlags.setRetryable(true);

        messageFlags.destroy();

        assertFalse(messageFlags.isRetryable());
    }
}
