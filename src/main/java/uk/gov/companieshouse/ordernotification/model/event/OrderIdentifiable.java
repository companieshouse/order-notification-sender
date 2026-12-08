package uk.gov.companieshouse.ordernotification.model.event;

/**
 * Identifies an order by reference number and number of retries.
 */
public interface OrderIdentifiable {
    String getOrderURI();
    int getRetryCount();
}
