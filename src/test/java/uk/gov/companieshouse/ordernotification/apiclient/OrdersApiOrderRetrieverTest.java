package uk.gov.companieshouse.ordernotification.apiclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.order.PrivateOrderResourceHandler;
import uk.gov.companieshouse.api.handler.order.request.OrdersGet;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.api.model.order.OrdersApi;
import uk.gov.companieshouse.ordernotification.exception.OrdersResponseException;
import uk.gov.companieshouse.ordernotification.exception.OrdersServiceException;

@ExtendWith(MockitoExtension.class)
class OrdersApiOrderRetrieverTest {

    @InjectMocks
    private OrdersApiOrderRetriever serviceUnderTest;

    @Mock
    private Supplier<InternalApiClient> internalPrivateApiClientSupplier;
    @Mock
    private InternalApiClient internalApiClient;
    @Mock
    private PrivateOrderResourceHandler privateOrderResourceHandler;
    @Mock
    private OrdersGet ordersGet;
    @Mock
    private ApiResponse<OrdersApi> ordersResponse;
    @Mock
    private OrdersApi ordersApi;
    @Mock
    private ApiErrorResponseException apiErrorResponseException;

    @Test
    void shouldReturnOrdersWrapperWhenOrdersApiCallSucceeds() throws Exception {
        when(internalPrivateApiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.privateOrderResourceHandler()).thenReturn(privateOrderResourceHandler);
        when(privateOrderResourceHandler.getOrder("/orders/1234")).thenReturn(ordersGet);
        when(ordersGet.execute()).thenReturn(ordersResponse);
        when(ordersResponse.getData()).thenReturn(ordersApi);

        OrdersApiWrappable result = serviceUnderTest.getOrderData("/orders/1234");

        assertSame(ordersApi, result.ordersApi());
    }

    @Test
    void shouldThrowOrdersResponseExceptionWhenOrdersApiReturnsNon404Error() throws Exception {
        when(internalPrivateApiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.privateOrderResourceHandler()).thenReturn(privateOrderResourceHandler);
        when(privateOrderResourceHandler.getOrder("/orders/1234")).thenReturn(ordersGet);
        when(ordersGet.execute()).thenThrow(apiErrorResponseException);
        when(apiErrorResponseException.getMessage()).thenReturn("Orders API unavailable");
        when(apiErrorResponseException.getStatusCode()).thenReturn(500);

        OrdersResponseException ex = assertThrows(
                OrdersResponseException.class,
                () -> serviceUnderTest.getOrderData("/orders/1234"));

        assertEquals("Order URI /orders/1234, API exception Orders API unavailable, HTTP status 500",
                ex.getMessage());
    }

    @Test
    void shouldThrowOrdersServiceExceptionWhenOrdersApiReturns404() throws Exception {
        when(internalPrivateApiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.privateOrderResourceHandler()).thenReturn(privateOrderResourceHandler);
        when(privateOrderResourceHandler.getOrder("/orders/1234")).thenReturn(ordersGet);
        when(ordersGet.execute()).thenThrow(apiErrorResponseException);
        when(apiErrorResponseException.getMessage()).thenReturn("Resource not found");
        when(apiErrorResponseException.getStatusCode()).thenReturn(404);

        OrdersServiceException ex = assertThrows(
                OrdersServiceException.class,
                () -> serviceUnderTest.getOrderData("/orders/1234"));

        assertEquals("Order URI /orders/1234, API exception Resource not found, HTTP status 404",
                ex.getMessage());
    }

    @Test
    void shouldThrowOrdersServiceExceptionWhenOrderUriIsInvalid() {
        OrdersServiceException ex = assertThrows(
                OrdersServiceException.class,
                () -> serviceUnderTest.getOrderData("://bad-uri"));

        assertEquals("Unrecognised uri pattern: ://bad-uri", ex.getMessage());
    }

    @Test
    void shouldThrowOrdersServiceExceptionWhenOrderUriPathIsBlank() {
        OrdersServiceException ex = assertThrows(
                OrdersServiceException.class,
                () -> serviceUnderTest.getOrderData("https://api.example.com"));

        assertEquals("Unrecognised uri pattern: https://api.example.com", ex.getMessage());
    }
}
