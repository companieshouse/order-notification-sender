package uk.gov.companieshouse.ordernotification.kafka;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.OrdersServiceException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.services.OrderNotificationSenderService;
import uk.gov.companieshouse.orders.OrderReceived;

@Component
public class Consumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    private final OrderNotificationSenderService orderNotificationSenderService;
    private final MessageFlags messageFlags;

    public Consumer(OrderNotificationSenderService orderNotificationSenderService, MessageFlags messageFlags) {
        this.orderNotificationSenderService = orderNotificationSenderService;
        this.messageFlags = messageFlags;
    }

    @KafkaListener(
            id = "${kafka.consumer.group}",
            containerFactory = "listenerContainerFactory",
            topics = "${kafka.consumer.topic}",
            groupId = "${kafka.consumer.group}"
    )
    public void consume(Message<OrderReceived> message) {
        try {
            orderNotificationSenderService.processMessage(message.getPayload());
        } catch (OrdersServiceException ex) {
            LOGGER.error("Non-retryable order enrichment failure", ex);
        } catch (NonRetryableException ex) {
            LOGGER.error("Non-retryable email processing failure", ex);
        } catch (RetryableException ex) {
            messageFlags.setRetryable(true);
            throw ex;
        }
    }
}
