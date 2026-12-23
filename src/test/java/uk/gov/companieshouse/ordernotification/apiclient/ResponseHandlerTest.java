package uk.gov.companieshouse.ordernotification.apiclient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;

class ResponseHandlerTest {

    private final ResponseHandler responseHandler = new ResponseHandler();

    @Test
    void shouldThrowNonRetryableForBadRequestStatus() {
        ApiErrorResponseException exception = mock(ApiErrorResponseException.class);
        when(exception.getStatusCode()).thenReturn(400);

        assertThrows(NonRetryableException.class, () -> responseHandler.handle(exception));
    }

    @Test
    void shouldThrowNonRetryableForConflictStatus() {
        ApiErrorResponseException exception = mock(ApiErrorResponseException.class);
        when(exception.getStatusCode()).thenReturn(409);

        assertThrows(NonRetryableException.class, () -> responseHandler.handle(exception));
    }

    @Test
    void shouldThrowRetryableForNonStandardStatusCode() {
        ApiErrorResponseException exception = mock(ApiErrorResponseException.class);
        when(exception.getStatusCode()).thenReturn(460);

        assertThrows(RetryableException.class, () -> responseHandler.handle(exception));
    }

    @Test
    void shouldThrowRetryableForInformationalStatusCode() {
        ApiErrorResponseException exception = mock(ApiErrorResponseException.class);
        when(exception.getStatusCode()).thenReturn(199);

        assertThrows(RetryableException.class, () -> responseHandler.handle(exception));
    }
}
