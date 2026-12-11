package uk.gov.companieshouse.ordernotification.exception;


/**
 * Raised if an error occurs when mapping an order resource.
 */
public class MappingException extends NonRetryableFailureException {

    public MappingException(String message, Throwable cause) {
        super(message, cause);
    }
}
