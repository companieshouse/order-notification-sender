package uk.gov.companieshouse.ordernotification.apiclient;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import com.google.api.client.http.HttpHeaders;
import com.google.api.client.http.HttpResponseException.Builder;
import java.util.Arrays;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.exception.URIValidationException;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;

@Component
public class ResponseHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);
    private static final String API_INFO_STACK_TRACE_MESSAGE = "PATCH call to API failed, status code: %d. %s";
    private static final String API_ERROR_MESSAGE = "PATCH call to API failed, status code: %d";
    private static final String URI_VALIDATION_EXCEPTION_MESSAGE = "Invalid URI";

    public void handle(ApiErrorResponseException ex) {
        final int statusCode = ex.getStatusCode();
        final HttpStatus httpStatus = HttpStatus.valueOf(ex.getStatusCode());

        String errorMsg = API_ERROR_MESSAGE.formatted(statusCode);
        if (HttpStatus.CONFLICT.equals(httpStatus) || HttpStatus.BAD_REQUEST.equals(httpStatus)) {
            LOGGER.error(errorMsg, ex, DataMapHolder.getLogMap());
            throw new NonRetryableException(errorMsg, ex);
        } else {
            String infoMsg = API_INFO_STACK_TRACE_MESSAGE.formatted(statusCode, Arrays.toString(ex.getStackTrace()));
            LOGGER.info(infoMsg, DataMapHolder.getLogMap());
            throw new RetryableException(errorMsg, ex);
        }
    }

    public void handle(URIValidationException ex) {
        LOGGER.error(URI_VALIDATION_EXCEPTION_MESSAGE, ex, DataMapHolder.getLogMap());
        throw new NonRetryableException(URI_VALIDATION_EXCEPTION_MESSAGE, ex);
    }

    public void handle(int statusCode) {
        Builder exBuilder = new Builder(statusCode, "status code: %d".formatted(statusCode), new HttpHeaders());
        handle(new ApiErrorResponseException(exBuilder));
    }
}
