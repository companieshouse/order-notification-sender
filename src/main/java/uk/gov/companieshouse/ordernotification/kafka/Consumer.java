package uk.gov.companieshouse.ordernotification.kafka;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.services.OrderNotificationSenderService;
import uk.gov.companieshouse.orders.OrderReceived;

@Component
public class Consumer {

    private final OrderNotificationSenderService orderNotificationSenderService;
    private final MessageFlags messageFlags;

    public Consumer(OrderNotificationSenderService orderNotificationSenderService, MessageFlags messageFlags) {
        this.orderNotificationSenderService = orderNotificationSenderService ;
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
        } catch (RetryableException ex) {
            messageFlags.setRetryable(true);
            throw ex;
        }
    }
}
