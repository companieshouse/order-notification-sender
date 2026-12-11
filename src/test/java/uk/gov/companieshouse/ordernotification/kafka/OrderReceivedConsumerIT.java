
package uk.gov.companieshouse.ordernotification.kafka;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.junit.jupiter.api.Assertions.fail;

import com.github.tomakehurst.wiremock.client.WireMock;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.apache.commons.io.IOUtils;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import uk.gov.companieshouse.orders.OrderReceived;

@SpringBootTest
@Import({KafkaConfig.class, TestKafkaConfig.class})
@TestPropertySource(locations = "classpath:application-stubbed.properties")
class OrderReceivedConsumerIT extends AbstractKafkaIT{

    private static int orderId = 123456;

    @AfterEach
    void teardown() {
        WireMock.reset();
        ++orderId;
    }

    @ParameterizedTest
    @MethodSource("orderReceivedFixturesProvider")
    void testConsumesOrderReceivedFromMainTopic(String fixtureFile) throws InterruptedException, IOException {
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

        // given
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri(getOrderReference());
        byte[] message = writePayloadToBytes(orderReceived, OrderReceived.class);

        // when
        testProducer.send(new ProducerRecord<>(MAIN_TOPIC, 0, System.currentTimeMillis(), "key", message));
        if (!testConsumerAspect.getLatch().await(60L, TimeUnit.SECONDS)) {
            fail("Timed out waiting for latch");
        }

        // then
        WireMock.verify(1, postRequestedFor(urlEqualTo("/send-email")));
    }

    @ParameterizedTest
    @MethodSource("orderReceivedFixturesProvider")
    void testConsumesOrderReceivedFromRetryTopic(String fixtureFile) throws InterruptedException, IOException {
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

        byte[] message = writePayloadToBytes(getOrderReceived(), OrderReceived.class);

        // when
        testProducer.send(new ProducerRecord<>(MAIN_TOPIC, 0, System.currentTimeMillis(), "key", message));
        if (!testConsumerAspect.getLatch().await(60L, TimeUnit.SECONDS)) {
            fail("Timed out waiting for latch");
        }

        // then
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

    private OrderReceived getOrderReceived() {
        OrderReceived orderReceived = new OrderReceived();
        orderReceived.setOrderUri(getOrderReference());
        return orderReceived;
    }

    private String getOrderReference() {
        return "/orders/" + orderId;
    }
}