package uk.gov.companieshouse.ordernotification.apiclient;

import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;

/**
 * Raised if an error occurs when fetching an order resource.
 */
public class OrdersResponseException extends RetryableException {


    public OrdersResponseException(String message) {
        super(message);
    }

    public OrdersResponseException(String formatted, ApiErrorResponseException ex) {
        super(formatted, ex);
    }
}
