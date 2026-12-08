package uk.gov.companieshouse.ordernotification.apiclient.order;

import uk.gov.companieshouse.ordernotification.exception.RetryableErrorException;

/**
 * Raised if an error occurs when fetching an order resource.
 */
public class OrdersResponseException extends RetryableErrorException {

    public OrdersResponseException(String message, Throwable e) {
        super(message, e);
    }
}
