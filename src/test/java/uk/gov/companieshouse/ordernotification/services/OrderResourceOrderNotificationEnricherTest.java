package uk.gov.companieshouse.ordernotification.services;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.companieshouse.ordernotification.apiclient.OrderRetrievable;
import uk.gov.companieshouse.ordernotification.apiclient.OrdersApiWrappable;
import uk.gov.companieshouse.ordernotification.apiclient.OrdersResponseException;
import uk.gov.companieshouse.ordernotification.fixtures.TestConstants;
import uk.gov.companieshouse.ordernotification.mapping.OrdersApiDetailsMapper;
import uk.gov.companieshouse.ordernotification.model.EmailSend;

@ExtendWith(MockitoExtension.class)
class OrderResourceOrderNotificationEnricherTest {

    @Mock
    private OrderRetrievable orderRetrievable;

    @Mock
    private OrdersApiWrappable ordersApiWrappable;

    @Mock
    private OrdersApiDetailsMapper ordersApiMapper;

    @InjectMocks
    private OrderResourceOrderNotificationEnricher enricher;

    @Test
    void shouldPropagateOrdersResponseExceptionFromRetriever() {
        // given
        when(orderRetrievable.getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE))
                .thenThrow(new OrdersResponseException("Retriever failed"));

        // when
        Executable actual = () -> enricher.enrich(TestConstants.ORDER_NOTIFICATION_REFERENCE);

        // then
        assertThrows(OrdersResponseException.class, actual);
        verify(orderRetrievable).getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE);
        verifyNoInteractions(ordersApiMapper);
    }

    @Test
    void shouldPropagateRuntimeExceptionFromMapper() {
        // given
        when(orderRetrievable.getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE)).thenReturn(ordersApiWrappable);
        when(ordersApiMapper.mapToEmailSend(ordersApiWrappable))
                .thenThrow(new IllegalArgumentException("Map failed"));

        // when
        Executable actual = () -> enricher.enrich(TestConstants.ORDER_NOTIFICATION_REFERENCE);

        // then
        assertThrows(IllegalArgumentException.class, actual);
        verify(orderRetrievable).getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE);
        verify(ordersApiMapper).mapToEmailSend(ordersApiWrappable);
    }

    @Test
    void shouldRetrieveOrderAndMapToEmailSend() {
        // given
        EmailSend expected = new EmailSend();
        when(orderRetrievable.getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE)).thenReturn(ordersApiWrappable);
        when(ordersApiMapper.mapToEmailSend(ordersApiWrappable)).thenReturn(expected);

        // when
        EmailSend emailSend = enricher.enrich(TestConstants.ORDER_NOTIFICATION_REFERENCE);

        // then
        assertSame(expected, emailSend);
        verify(orderRetrievable).getOrderData(TestConstants.ORDER_NOTIFICATION_REFERENCE);
        verify(ordersApiMapper).mapToEmailSend(ordersApiWrappable);
    }
}
