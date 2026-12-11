package uk.gov.companieshouse.ordernotification.exception;

import uk.gov.companieshouse.api.error.ApiErrorResponseException;

/**
 * A recoverable exception has occurred e.g. due to a service that is temporarily unavailable.
 */
public class RetryableException extends RuntimeException {

    public RetryableException(String message) {
        super(message);
    }

    public RetryableException(String formatted, ApiErrorResponseException ex) {
        super(formatted, ex);
    }

    public RetryableException(String message, Throwable cause) {
        super(message, cause);
    }
}