package uk.gov.companieshouse.ordernotification.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.kafka.retrytopic.RetryTopicHeaders.DEFAULT_HEADER_ATTEMPTS;
import static org.springframework.kafka.support.KafkaHeaders.OFFSET;
import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_PARTITION;
import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_TOPIC;

import java.nio.ByteBuffer;
import java.util.Map;
import java.util.regex.Pattern;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;

import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.orders.OrderReceived;

@ExtendWith(MockitoExtension.class)
class LoggingKafkaListenerAspectTest {

    private static final String TOPIC = "order-received";

    private static final Pattern INFO_EVENT_PATTERN = Pattern.compile(
            "event: info|\"event\":\"info\"");
    private static final Pattern ERROR_EVENT_PATTERN = Pattern.compile(
            "event: error|\"event\":\"error\"");
    private static final Pattern MAX_RETRY_ATTEMPTS_REACHED_PATTERN = Pattern.compile(
            "error: Max retry attempts reached|\"message\":\"Max retry attempts reached\"");
    private static final Pattern ORDER_ID_UNKNOWN_PATTERN = Pattern.compile(
            "order_id: unknown|\"order_id\":\"unknown\"");
    private static final Pattern RETRY_COUNT_ZERO_PATTERN = Pattern.compile(
            "retry_count: 0|\"retry_count\":0");
    private static final Pattern RETRY_COUNT_FOUR_PATTERN = Pattern.compile(
            "retry_count: 4|\"retry_count\":4");
    private static final Pattern MAIN_TOPIC_PATTERN = Pattern.compile(
            "topic: order-received|\"topic\":\"order-received\"");
    private static final Pattern PARTITION_ZERO_PATTERN = Pattern.compile(
            "partition: 0|\"partition\":0");
    private static final Pattern OFFSET_ZERO_PATTERN = Pattern.compile(
            "offset: 0|\"offset\":0");
    private static final String ORDER_ID = "12345678";
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile(
            "order_id: %s|\"order_id\":\"%s\"".formatted(ORDER_ID, ORDER_ID));

    private LoggingKafkaListenerAspect aspect;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private Message<OrderReceived> message;

    @Mock
    private OrderReceived orderReceived;

    @Mock
    private Message<String> invalidMessage;

    @BeforeEach
    void setUp() {
        aspect = new LoggingKafkaListenerAspect(5);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldManageStructuredLogging(CapturedOutput capture) throws Throwable {
        // given
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));
        Object expected = "result";
        when(message.getHeaders()).thenReturn(headers);
        when(joinPoint.getArgs()).thenReturn(new Object[]{message});
        when(message.getPayload()).thenReturn(orderReceived);
        when(orderReceived.getOrderUri()).thenReturn("http://localhost:8889/orders/12345678");
        when(joinPoint.proceed()).thenReturn(expected);

        // when
        Object actual = aspect.manageStructuredLogging(joinPoint);

        //then
        assertEquals(expected, actual);
        assertTrue(capture.getOut().contains("Processing message"));
        assertTrue(capture.getOut().contains("Order received message processing completed"));
        verifyInfoLogMap(capture);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldLogInfoWhenRetryableException(CapturedOutput capture) throws Throwable {
        // given
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));

        when(joinPoint.getArgs()).thenReturn(new Object[]{message});
        when(message.getPayload()).thenReturn(orderReceived);
        when(message.getHeaders()).thenReturn(headers);
        when(orderReceived.getOrderUri()).thenReturn("http://localhost:8889/orders/12345678");

        when(joinPoint.proceed()).thenThrow(RetryableException.class);

        // when
        Executable actual = () -> aspect.manageStructuredLogging(joinPoint);

        //then
        assertThrows(RetryableException.class, actual);
        assertTrue(capture.getOut().contains("RetryableException exception thrown"));
        verifyInfoLogMap(capture);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldLogInfoWhenRetryableExceptionMaxAttempts(CapturedOutput capture) throws Throwable {
        // given
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        // attempt header returns a byte array not an integer
                        DEFAULT_HEADER_ATTEMPTS, ByteBuffer.allocate(4).putInt(5).array(),
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));
        when(joinPoint.getArgs()).thenReturn(new Object[]{message});
        when(message.getPayload()).thenReturn(orderReceived);
        when(message.getHeaders()).thenReturn(headers);
        when(orderReceived.getOrderUri()).thenReturn("http://localhost:8889/orders/12345678");
        when(joinPoint.proceed()).thenThrow(RetryableException.class);

        // when
        Executable actual = () -> aspect.manageStructuredLogging(joinPoint);

        //then
        assertThrows(RetryableException.class, actual);
        assertTrue(ERROR_EVENT_PATTERN.matcher(capture.getOut()).find());
        assertTrue(MAX_RETRY_ATTEMPTS_REACHED_PATTERN.matcher(capture.getOut()).find());
        assertTrue(RETRY_COUNT_FOUR_PATTERN.matcher(capture.getOut()).find());
        assertTrue(MAIN_TOPIC_PATTERN.matcher(capture.getOut()).find());
        assertTrue(PARTITION_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(OFFSET_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(ORDER_ID_PATTERN.matcher(capture.getOut()).find());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldLogInfoWhenInvalidPayload(CapturedOutput capture) throws Throwable {
        // given
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));
        when(joinPoint.getArgs()).thenReturn(new Object[]{invalidMessage});
        when(invalidMessage.getPayload()).thenReturn("message payload");
        when(invalidMessage.getHeaders()).thenReturn(headers);
        when(joinPoint.proceed()).thenReturn("result");

        // when
        Object actual = aspect.manageStructuredLogging(joinPoint);

        //then
        assertEquals("result", actual);
        assertTrue(capture.getOut().contains("Processing message"));
        assertTrue(capture.getOut().contains("Order received message processing completed"));
        assertTrue(ORDER_ID_UNKNOWN_PATTERN.matcher(capture.getOut()).find());
        assertTrue(RETRY_COUNT_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(MAIN_TOPIC_PATTERN.matcher(capture.getOut()).find());
        assertTrue(PARTITION_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(OFFSET_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertFalse(capture.getOut().contains("transaction_id"));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldLogErrorWhenOrderUriIsNull(CapturedOutput capture) throws Throwable {
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));
        when(message.getHeaders()).thenReturn(headers);
        when(joinPoint.getArgs()).thenReturn(new Object[]{message});
        when(message.getPayload()).thenReturn(orderReceived);
        when(orderReceived.getOrderUri()).thenReturn(null);
        when(joinPoint.proceed()).thenReturn("result");

        Object actual = aspect.manageStructuredLogging(joinPoint);

        assertEquals("result", actual);
        assertTrue(capture.getOut().contains("Order URI is null or blank"));
        assertTrue(ORDER_ID_UNKNOWN_PATTERN.matcher(capture.getOut()).find());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void shouldLogErrorWhenOrderUriPathIsInvalid(CapturedOutput capture) throws Throwable {
        MessageHeaders headers = new MessageHeaders(
                Map.of(
                        RECEIVED_TOPIC, TOPIC,
                        RECEIVED_PARTITION, 0,
                        OFFSET, 0L));
        when(message.getHeaders()).thenReturn(headers);
        when(joinPoint.getArgs()).thenReturn(new Object[]{message});
        when(message.getPayload()).thenReturn(orderReceived);
        when(orderReceived.getOrderUri()).thenReturn("http://localhost:8889/not-orders/12345678");

        Executable actual = () -> aspect.manageStructuredLogging(joinPoint);

        assertThrows(IllegalStateException.class, actual);
        assertTrue(capture.getOut().contains("Invalid order URI path: http://localhost:8889/not-orders/12345678"));
    }

    private static void verifyInfoLogMap(CapturedOutput capture) {
        assertTrue(INFO_EVENT_PATTERN.matcher(capture.getOut()).find());
        assertTrue(ORDER_ID_PATTERN.matcher(capture.getOut()).find());
        assertTrue(RETRY_COUNT_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(MAIN_TOPIC_PATTERN.matcher(capture.getOut()).find());
        assertTrue(PARTITION_ZERO_PATTERN.matcher(capture.getOut()).find());
        assertTrue(OFFSET_ZERO_PATTERN.matcher(capture.getOut()).find());
    }
}