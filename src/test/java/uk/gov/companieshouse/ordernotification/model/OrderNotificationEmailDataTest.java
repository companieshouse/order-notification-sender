package uk.gov.companieshouse.ordernotification.model;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class OrderNotificationEmailDataTest {

    @Test
    void shouldChangeHashCodeWhenFieldsChange() {
        OrderNotificationEmailData first = new OrderNotificationEmailData();
        first.setOrderId("ORD-1");

        OrderNotificationEmailData second = new OrderNotificationEmailData();
        second.setOrderId("ORD-2");

        assertNotEquals(first.hashCode(), second.hashCode());
    }
}
