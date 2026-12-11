package uk.gov.companieshouse.ordernotification.logging;

import static org.springframework.kafka.retrytopic.RetryTopicHeaders.DEFAULT_HEADER_ATTEMPTS;
import static org.springframework.kafka.support.KafkaHeaders.OFFSET;
import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_PARTITION;
import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_TOPIC;
import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.Optional;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.stereotype.Component;

import uk.gov.companieshouse.filing.processed.FilingProcessed;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.ordernotification.exception.RetryableException;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.orders.OrderReceived;

@Component
@Aspect
class LoggingKafkaListenerAspect {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);
    private static final String LOG_MESSAGE_RECEIVED = "Processing message";
    private static final String LOG_MESSAGE_PROCESSED = "Order received message processing completed";
    private static final String EXCEPTION_MESSAGE = "%s exception thrown";
    private static final Pattern ORDER_URI_PATTERN = Pattern.compile("^/orders/([^/]+)$");

    private final int maxAttempts;

    LoggingKafkaListenerAspect(@Value("${kafka.consumer.retry.max-attempts}") int maxAttempts) {
        this.maxAttempts = maxAttempts;
    }

    @Around("@annotation(org.springframework.kafka.annotation.KafkaListener)")
    public Object manageStructuredLogging(ProceedingJoinPoint joinPoint) throws Throwable {
        int retryCount = 0;
        try {
            Message<?> message = (Message<?>) joinPoint.getArgs()[0];
            MessageHeaders headers = message.getHeaders();

            String topic = (String) headers.get(RECEIVED_TOPIC);
            Integer partition = (Integer) headers.get(RECEIVED_PARTITION);
            Long offset = (Long) headers.get(OFFSET);

            DataMapHolder.initialise("%s-%d-%d".formatted(topic, partition, offset));

            retryCount = Optional.ofNullable(headers.get(DEFAULT_HEADER_ATTEMPTS))
                    .map(attempts -> ByteBuffer.wrap((byte[]) attempts).getInt())
                    .orElse(1) - 1;

            DataMapHolder.get()
                    .retryCount(retryCount)
                    .topic(topic)
                    .partition(partition)
                    .offset(offset);

            // Add to log map last to ensure other headers are logged in the event of invalid payload
            DataMapHolder.get().orderId(extractOrderId((message.getPayload())));

            LOGGER.info(LOG_MESSAGE_RECEIVED, DataMapHolder.getLogMap());

            Object result = joinPoint.proceed();

            LOGGER.info(LOG_MESSAGE_PROCESSED, DataMapHolder.getLogMap());

            return result;
        } catch (RetryableException ex) {
            // maxAttempts includes first attempt which is not a retry
            if (retryCount >= maxAttempts - 1) {
                LOGGER.error("Max retry attempts reached", ex, DataMapHolder.getLogMap());
            } else {
                LOGGER.info(EXCEPTION_MESSAGE.formatted(ex.getClass().getSimpleName()), DataMapHolder.getLogMap());
            }
            throw ex;
        } catch (Exception ex) {
            LOGGER.error("Exception thrown", ex, DataMapHolder.getLogMap());
            throw ex;
        } finally {
            DataMapHolder.clear();
        }
    }

    private String extractOrderId(final Object payload) {
        if (!(payload instanceof OrderReceived data)) {
            String errorMessage = "Invalid payload type, payload: [%s]".formatted(String.valueOf(payload));
            LOGGER.error(errorMessage, DataMapHolder.getLogMap());
            throw new NonRetryableException(errorMessage);
        }

        final String orderUri = data.getOrderUri();
        if (orderUri == null || orderUri.isBlank()) {
            String errorMessage ="Order URI is null or blank";
            LOGGER.error(errorMessage, DataMapHolder.getLogMap());
            throw new NonRetryableException(errorMessage);
        }

        final String path = URI.create(orderUri).getPath();
        final Matcher matcher = ORDER_URI_PATTERN.matcher(path);
        if (!matcher.matches()) {
            String errorMessage = "Invalid order URI path: " + orderUri;
            LOGGER.error(errorMessage, DataMapHolder.getLogMap());
            throw new NonRetryableException(errorMessage);
        }

        return matcher.group(1);
    }
}