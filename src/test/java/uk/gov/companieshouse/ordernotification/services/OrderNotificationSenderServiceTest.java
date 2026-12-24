package uk.gov.companieshouse.ordernotification.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.chskafka.SendEmail;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.chskafka.PrivateSendEmailHandler;
import uk.gov.companieshouse.api.handler.chskafka.request.PrivateSendEmailPost;
import uk.gov.companieshouse.api.http.HttpClient;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.ordernotification.model.EmailSend;
import uk.gov.companieshouse.orders.OrderReceived;

@ExtendWith(MockitoExtension.class)
class OrderNotificationSenderServiceTest {

    @InjectMocks
    private OrderNotificationSenderService serviceUnderTest;

    @Mock
    private OrderNotificationEnrichable orderNotificationEnricher;
    @Mock
    private Supplier<InternalApiClient> apiClientSupplier;
    @Mock
    private InternalApiClient internalApiClient;
    @Mock
    private HttpClient httpClient;
    @Mock
    private PrivateSendEmailHandler privateSendEmailHandler;
    @Mock
    private PrivateSendEmailPost privateSendEmailPost;

    @Test
    void shouldEnrichAndPostSendEmailOnSuccess() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenReturn(new ApiResponse<>(200, null, null));

        serviceUnderTest.processMessage(orderReceived);

        ArgumentCaptor<SendEmail> sendEmailCaptor = ArgumentCaptor.forClass(SendEmail.class);
        verify(privateSendEmailHandler).postSendEmail(eq("/send-email"), sendEmailCaptor.capture());
        SendEmail postedEmail = sendEmailCaptor.getValue();

        assertEquals("app-id", postedEmail.getAppId());
        assertEquals("message-id", postedEmail.getMessageId());
        assertEquals("message-type", postedEmail.getMessageType());
        assertEquals("dev@example.com", postedEmail.getEmailAddress());
        assertNotNull(postedEmail.getJsonData());
        assertEquals("{\"key\":\"value\"}", postedEmail.getJsonData());

        verify(orderNotificationEnricher).enrich("/orders/12345678");
        verify(httpClient).setRequestId(anyString());
        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowRetryableExceptionForApiErrorResponse() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        ApiErrorResponseException apiException = org.mockito.Mockito.mock(ApiErrorResponseException.class);
        when(apiException.getStatusCode()).thenReturn(460);

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenThrow(apiException);

        assertThrows(RetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowNonRetryableExceptionForBadRequestApiErrorResponse() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        ApiErrorResponseException apiException = org.mockito.Mockito.mock(ApiErrorResponseException.class);
        when(apiException.getStatusCode()).thenReturn(400);

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenThrow(apiException);

        assertThrows(NonRetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowRetryableExceptionForNon2xxApiResponseStatus() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenReturn(new ApiResponse<>(460, null, null));

        assertThrows(RetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowNonRetryableExceptionForBadRequestApiResponseStatus() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenReturn(new ApiResponse<>(400, null, null));

        assertThrows(NonRetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowRetryableExceptionForInformationalApiResponseStatus() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenReturn(new ApiResponse<>(199, null, null));

        assertThrows(RetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldThrowNonRetryableExceptionForConflictApiErrorResponse() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        ApiErrorResponseException apiException = org.mockito.Mockito.mock(ApiErrorResponseException.class);
        when(apiException.getStatusCode()).thenReturn(409);

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenThrow(apiException);

        assertThrows(NonRetryableException.class, () -> serviceUnderTest.processMessage(orderReceived));

        verify(privateSendEmailPost).execute();
    }

    @Test
    void shouldUseRequestIdFromContextWhenPresent() throws Exception {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");

        EmailSend emailSend = new EmailSend();
        emailSend.setAppId("app-id");
        emailSend.setMessageId("message-id");
        emailSend.setMessageType("message-type");
        emailSend.setEmailAddress("dev@example.com");
        emailSend.setData("{\"key\":\"value\"}");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("x-request-id", "request-id-123");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        when(orderNotificationEnricher.enrich("/orders/12345678")).thenReturn(emailSend);
        when(apiClientSupplier.get()).thenReturn(internalApiClient);
        when(internalApiClient.getHttpClient()).thenReturn(httpClient);
        when(internalApiClient.sendEmailHandler()).thenReturn(privateSendEmailHandler);
        when(privateSendEmailHandler.postSendEmail(eq("/send-email"), any(SendEmail.class)))
                .thenReturn(privateSendEmailPost);
        when(privateSendEmailPost.execute()).thenReturn(new ApiResponse<>(200, null, null));

        try {
            serviceUnderTest.processMessage(orderReceived);
            verify(httpClient).setRequestId("request-id-123");
        } finally {
            RequestContextHolder.resetRequestAttributes();
        }
    }
}
