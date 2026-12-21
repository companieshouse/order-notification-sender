package uk.gov.companieshouse.ordernotification.kafka;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.commons.io.IOUtils;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import uk.gov.companieshouse.orders.OrderReceived;

@SpringBootTest
class ConsumerNonRetryableApiSendIT extends AbstractKafkaIT {

    @ParameterizedTest
    @MethodSource("nonRetryableStatuses")
    void testDoesNotRepublishWhenSendEmailReturnsNonRetryableStatus(int statusCode) throws Exception {
        // given
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri("/orders/12345678");
        byte[] message = writePayloadToBytes(orderReceived, OrderReceived.class);

        stubFor(get("/orders/12345678")
                .willReturn(aResponse()
                        .withStatus(HttpStatus.OK.value())
                        .withHeader(HttpHeaders.CONTENT_TYPE, "application/json")
                        .withBody(IOUtils.resourceToString(
                                "/fixtures/certified-certificate.json",
                                StandardCharsets.UTF_8))));

        stubFor(post("/send-email")
                .willReturn(aResponse()
                        .withStatus(statusCode)));

        // when
        testProducer.send(new ProducerRecord<>(MAIN_TOPIC, 0, System.currentTimeMillis(), "key", message));
        if (!testConsumerAspect.getLatch().await(60L, TimeUnit.SECONDS)) {
            fail("Timed out waiting for latch");
        }

        // then
        ConsumerRecords<?, ?> consumerRecords = KafkaTestUtils.getRecords(testConsumer, Duration.ofMillis(10000L), 2);
        assertThat(recordsPerTopic(consumerRecords, MAIN_TOPIC)).isOne();
        assertThat(recordsPerTopic(consumerRecords, RETRY_TOPIC)).isZero();
        assertThat(recordsPerTopic(consumerRecords, ERROR_TOPIC)).isZero();
        assertThat(recordsPerTopic(consumerRecords, INVALID_TOPIC)).isZero();
        com.github.tomakehurst.wiremock.client.WireMock.verify(1, postRequestedFor(urlEqualTo("/send-email")));
    }

    private static Stream<Integer> nonRetryableStatuses() {
        return Stream.of(400, 409);
    }
}
