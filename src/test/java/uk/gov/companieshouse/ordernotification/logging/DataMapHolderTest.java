package uk.gov.companieshouse.ordernotification.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DataMapHolderTest {

    @Test
    void shouldReturnInitialisedOrderId() {
        DataMapHolder.clear();
        DataMapHolder.initialise("order-123");

        assertEquals("order-123", DataMapHolder.getOrderId());
    }

    @Test
    void shouldResetToUninitialisedAfterClear() {
        DataMapHolder.initialise("order-123");
        DataMapHolder.clear();

        assertEquals("uninitialised", DataMapHolder.getOrderId());
    }
}
