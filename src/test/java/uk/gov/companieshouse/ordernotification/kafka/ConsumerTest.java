package uk.gov.companieshouse.ordernotification.kafka;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.OrdersServiceException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.services.OrderNotificationSenderService;
import uk.gov.companieshouse.orders.OrderReceived;

@ExtendWith(MockitoExtension.class)
class ConsumerTest {

    @Mock
    private OrderNotificationSenderService orderNotificationSenderService;

    @AfterEach
    void clearThreadLocalState() {
        new MessageFlags().destroy();
    }

    @Test
    void shouldCallProcessMessageWhenConsumeCalled() {
        MessageFlags messageFlags = new MessageFlags();
        Consumer consumer = new Consumer(orderNotificationSenderService, messageFlags);
        Message<OrderReceived> message = MessageBuilder.withPayload(new OrderReceived()).build();

        consumer.consume(message);

        verify(orderNotificationSenderService).processMessage(message.getPayload());
    }

    @Test
    void shouldSwallowOrdersServiceException() {
        MessageFlags messageFlags = new MessageFlags();
        Consumer consumer = new Consumer(orderNotificationSenderService, messageFlags);
        Message<OrderReceived> message = MessageBuilder.withPayload(new OrderReceived()).build();
        doThrow(new OrdersServiceException("enrichment failed", new RuntimeException("cause")))
                .when(orderNotificationSenderService).processMessage(message.getPayload());

        consumer.consume(message);

        verify(orderNotificationSenderService).processMessage(message.getPayload());
    }

    @Test
    void shouldSwallowNonRetryableException() {
        MessageFlags messageFlags = new MessageFlags();
        Consumer consumer = new Consumer(orderNotificationSenderService, messageFlags);
        Message<OrderReceived> message = MessageBuilder.withPayload(new OrderReceived()).build();
        doThrow(new NonRetryableException("non-retryable"))
                .when(orderNotificationSenderService).processMessage(message.getPayload());

        consumer.consume(message);

        verify(orderNotificationSenderService).processMessage(message.getPayload());
    }

    @Test
    void shouldMarkRetryableAndRethrowRetryableException() {
        MessageFlags messageFlags = new MessageFlags();
        Consumer consumer = new Consumer(orderNotificationSenderService, messageFlags);
        Message<OrderReceived> message = MessageBuilder.withPayload(new OrderReceived()).build();
        RetryableException retryableException = new RetryableException("retryable");
        doThrow(retryableException).when(orderNotificationSenderService).processMessage(message.getPayload());

        RetryableException thrown = assertThrows(RetryableException.class, () -> consumer.consume(message));

        assertTrue(messageFlags.isRetryable());
        verify(orderNotificationSenderService).processMessage(message.getPayload());
        assertSame(retryableException, thrown);
    }
}
