package uk.gov.companieshouse.ordernotification.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class EmailConfigurationTest {

    @Test
    void shouldImplementEqualsAndHashCodeForSameValues() {
        EmailConfiguration first = buildConfig();
        EmailConfiguration second = buildConfig();

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void shouldNotBeEqualWhenValuesDiffer() {
        EmailConfiguration first = buildConfig();
        EmailConfiguration second = buildConfig();
        second.setDispatchDays(99);

        assertNotEquals(first, second);
    }

    private static EmailConfiguration buildConfig() {
        EmailConfiguration config = new EmailConfiguration();
        config.setDateFormat("dd MMMM yyyy");
        config.setSenderAddress("sender@test.com");
        config.setPaymentDateFormat("dd MMMM yyyy - HH:mm:ss");
        config.setApplicationId("order_notification_sender");
        config.setConfirmationMessage("Confirmation {0}");
        config.setDispatchDays(2);
        config.setMessageId("message-id");
        config.setMessageType("message-type");
        config.setFilingHistoryDateFormat("dd MMM yyyy");
        config.setChsUrl("https://chs.test");
        return config;
    }
}
