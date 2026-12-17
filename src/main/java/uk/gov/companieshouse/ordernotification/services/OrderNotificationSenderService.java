package uk.gov.companieshouse.ordernotification.services;

import static java.lang.String.format;
import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.chskafka.SendEmail;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.apiclient.ResponseHandler;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;
import uk.gov.companieshouse.orders.OrderReceived;

/**
 * Handles an order notification by enriching it with data fetched from the orders API.
 */
@Service
public class OrderNotificationSenderService  {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    private final OrderNotificationEnrichable orderEnricher;
    private final Supplier<InternalApiClient> internalApiClientSupplier;
    private final ResponseHandler responseHandler;
    public OrderNotificationSenderService(OrderNotificationEnrichable orderEnricher,
            @Qualifier("internalApiClientSupplier") Supplier<InternalApiClient> internalApiClientSupplier, ResponseHandler responseHandler) {
        this.orderEnricher = orderEnricher;
        this.internalApiClientSupplier = internalApiClientSupplier;
        this.responseHandler = responseHandler;
    }

    /**
     * Handles an order notification by enriching it with data fetched from the orders API. If an error occurs when
     * enriching the notification then a failure event will be published.
     *
     */
    @EventListener
    public void processMessage(final OrderReceived orderReceived) {

        try {
            LOGGER.debug("Preparing to enrich order; using order enricher...", DataMapHolder.getLogMap());
            var emailSend = orderEnricher.enrich(orderReceived.getOrderUri());

            var sendEmail = new SendEmail();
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
                responseHandler.handle(statusCode);
            }

            LOGGER.info(format("Posted '%s' type email to CHS Kafka API (AppId: %s): (Response %d)",
                    sendEmail.getMessageType(), sendEmail.getAppId(), statusCode));
        } catch (ApiErrorResponseException ex) {
            responseHandler.handle(ex);
        }
    }

    private Optional<String> getRequestId() {
        var attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if(attributes == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(attributes.getRequest().getHeader("x-request-id"));
    }

}
