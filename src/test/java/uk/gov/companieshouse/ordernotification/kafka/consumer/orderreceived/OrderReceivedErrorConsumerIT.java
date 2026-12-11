
package uk.gov.companieshouse.ordernotification.kafka.consumer.orderreceived;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static uk.gov.companieshouse.ordernotification.TestUtils.noOfRecordsForTopic;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.commons.io.IOUtils;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import uk.gov.companieshouse.ordernotification.kafka.KafkaConfig;
import uk.gov.companieshouse.ordernotification.kafka.KafkaTopics;
import uk.gov.companieshouse.ordernotification.config.TestConfig;
import uk.gov.companieshouse.ordernotification.kafka.PartitionOffset;
import uk.gov.companieshouse.orders.OrderReceived;

@SpringBootTest
@Import({KafkaConfig.class, TestConfig.class})
@TestPropertySource(locations = "classpath:application-stubbed.properties", properties = {
        "uk.gov.companieshouse.order-notification-sender.error-consumer=true",
        "chs.kafka.api.url=http://localhost:18090"})
@WireMockTest(httpPort = 18090)
@Disabled("Legacy error-consumer integration path superseded by newer Kafka retry flow")
class OrderReceivedErrorConsumerIT {

    private static int orderId = 123456;

    @Autowired
    private KafkaProducer<String, OrderReceived> orderReceivedProducer;

    @Autowired
    private KafkaConsumer<String, OrderReceived> orderReceivedRetryConsumer;

    @Autowired
    private OrderReceivedErrorConsumerAspect orderReceivedErrorConsumerAspect;

    @Autowired
    private KafkaTopics kafkaTopics;

    @Autowired
    private PartitionOffset errorRecoveryOffset;

    @Autowired
    private ErrorConsumerController errorConsumerController;

    @BeforeEach
    void setup() {
        errorRecoveryOffset.reset();
        errorConsumerController.resumeConsumerThread();
    }

    @AfterEach
    void teardown() {
        WireMock.reset();
        ++orderId;
    }

    @ParameterizedTest
    @MethodSource("orderReceivedFixturesProvider")
    void testConsumesOrderReceivedFromErrorTopic(String fixtureFile)
            throws ExecutionException, InterruptedException, IOException {
        // given
        WireMock.stubFor(get(urlEqualTo(getOrderReference()))
                .willReturn(aResponse()
                        .withStatus(HttpStatus.OK.value())
                        .withHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                        .withBody(IOUtils.resourceToString(
                                fixtureFile,
                                StandardCharsets.UTF_8))));
        WireMock.stubFor(post("/send-email")
                .willReturn(aResponse()
                        .withStatus(HttpStatus.OK.value())));
        orderReceivedErrorConsumerAspect.setBeforeProcessOrderReceivedEventLatch(new CountDownLatch(1));
        orderReceivedErrorConsumerAspect.setAfterOrderConsumedEventLatch(new CountDownLatch(1));

        // when
        ProducerRecord<String, OrderReceived> producerRecord = new ProducerRecord<>(
                kafkaTopics.getOrderReceivedError(),
                kafkaTopics.getOrderReceivedError(),
                getOrderReceived());
        orderReceivedProducer.send(producerRecord).get();
        orderReceivedErrorConsumerAspect.getBeforeProcessOrderReceivedEventLatch().countDown();
        orderReceivedErrorConsumerAspect.getAfterOrderConsumedEventLatch().await(30, TimeUnit.SECONDS);

        // then
        assertEquals(0, orderReceivedErrorConsumerAspect.getBeforeProcessOrderReceivedEventLatch().getCount());
        assertEquals(0, orderReceivedErrorConsumerAspect.getAfterOrderConsumedEventLatch().getCount());
        WireMock.verify(1, postRequestedFor(urlEqualTo("/send-email")));
    }

    private static Stream<String> orderReceivedFixturesProvider() {
        return Stream.of(
                "/fixtures/certified-certificate.json",
                "/fixtures/dissolved-certificate.json",
                "/fixtures/certified-copy.json",
                "/fixtures/missing-image-delivery.json"
        );
    }

    @Test
    void testPublishesOrderReceivedToRetryTopicWhenOrdersApiIsUnavailable()
            throws ExecutionException, InterruptedException {
        // given
        WireMock.stubFor(get(urlEqualTo(getOrderReference()))
                .willReturn(aResponse()
                        .withStatus(HttpStatus.INTERNAL_SERVER_ERROR.value())));
        orderReceivedErrorConsumerAspect.setAfterOrderConsumedEventLatch(new CountDownLatch(1));

        // when
        ProducerRecord<String, OrderReceived> producerRecord = new ProducerRecord<>(
                kafkaTopics.getOrderReceivedError(),
                kafkaTopics.getOrderReceivedError(),
                getOrderReceived());
        orderReceivedProducer.send(producerRecord).get();
        orderReceivedErrorConsumerAspect.getAfterOrderConsumedEventLatch().await(30, TimeUnit.SECONDS);
        ConsumerRecords<?, ?> consumerRecords = KafkaTestUtils.getRecords(orderReceivedRetryConsumer,
                Duration.ofMillis(30000L), 1);
        // then
        assertEquals(0, orderReceivedErrorConsumerAspect.getAfterOrderConsumedEventLatch().getCount());
        assertEquals(1, noOfRecordsForTopic(consumerRecords, kafkaTopics.getOrderReceivedRetry()));
    }

    private OrderReceived getOrderReceived() {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri(getOrderReference());
        return orderReceived;
    }

    private String getOrderReference() {
        return "/orders/ORD-111111-" + orderId;
    }
}