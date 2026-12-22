package uk.gov.companieshouse.ordernotification.services;

import static java.lang.String.format;
import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.chskafka.SendEmail;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;
import uk.gov.companieshouse.orders.OrderReceived;

/**
 * Handles an order notification by enriching it with data fetched from the orders API.
 */
@Service
public class OrderNotificationSenderService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);
    private static final String ERROR_POSTING_EMAIL_REQUEST = "Error POSTing email request to CHS Kafka API for message_id: %s, status code: %s";
    private static final String ERROR_UNEXPECTED_STATUS_CODE =
            "Unexpected status code response POSTing email request to CHS Kafka API for message_id: %s, status code: %s";

    private final OrderNotificationEnrichable orderEnricher;
    private final Supplier<InternalApiClient> internalApiClientSupplier;

    public OrderNotificationSenderService(OrderNotificationEnrichable orderEnricher,
            @Qualifier("internalApiClientSupplier") Supplier<InternalApiClient> internalApiClientSupplier) {
        this.orderEnricher = orderEnricher;
        this.internalApiClientSupplier = internalApiClientSupplier;
    }

    /**
     * Handles an order notification by enriching it with data fetched from the orders API. If an error occurs when enriching the
     * notification then a failure event will be published.
     *
     */
    public void processMessage(final OrderReceived orderReceived) {
        SendEmail sendEmail = null;

        try {
            LOGGER.debug("Preparing to enrich order; using order enricher...", DataMapHolder.getLogMap());
            var emailSend = orderEnricher.enrich(orderReceived.getOrderUri());

            sendEmail = new SendEmail();
            sendEmail.setAppId(emailSend.getAppId());
            sendEmail.setMessageId(emailSend.getMessageId());
            sendEmail.setMessageType(emailSend.getMessageType());
            sendEmail.setJsonData(emailSend.getData());
            sendEmail.setEmailAddress(emailSend.getEmailAddress());

            var requestId = getRequestId().orElse(UUID.randomUUID().toString());

            var apiClient = internalApiClientSupplier.get();
            apiClient.getHttpClient().setRequestId(requestId);

            var sendEmailHandler = apiClient.sendEmailHandler();
            var sendEmailPost = sendEmailHandler.postSendEmail("/send-email", sendEmail);

            ApiResponse<Void> response = sendEmailPost.execute();
            int statusCode = response.getStatusCode();
            if (statusCode < 200 || statusCode > 299) {
                handleErrorResponse(sendEmail, statusCode);
            }

            LOGGER.info(format("Posted '%s' type email to CHS Kafka API (AppId: %s): (Response %d)",
                    sendEmail.getMessageType(), sendEmail.getAppId(), statusCode));
        } catch (ApiErrorResponseException ex) {
            LOGGER.error("CHS Kafka API email request failed", ex, DataMapHolder.getLogMap());
            handleErrorResponse(sendEmail, ex.getStatusCode());
        }
    }

    private void handleErrorResponse(SendEmail sendEmail, int statusCode) {
        String messageId = sendEmail != null ? sendEmail.getMessageId() : "unknown";
        LOGGER.error(ERROR_UNEXPECTED_STATUS_CODE.formatted(messageId, statusCode), DataMapHolder.getLogMap());
        if (statusCode == 400 || statusCode == 409) {
            throw new NonRetryableException(ERROR_POSTING_EMAIL_REQUEST.formatted(messageId, statusCode));
        }
        throw new RetryableException(ERROR_POSTING_EMAIL_REQUEST.formatted(messageId, statusCode));
    }

    private Optional<String> getRequestId() {
        var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(attributes.getRequest().getHeader("x-request-id"));
    }

}
