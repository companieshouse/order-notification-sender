package uk.gov.companieshouse.ordernotification.kafka;

import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import com.google.common.collect.Iterables;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import org.apache.avro.io.DatumWriter;
import org.apache.avro.io.Encoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.reflect.ReflectDatumWriter;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.ConfluentKafkaContainer;

@Import(TestKafkaConfig.class)
@WireMockTest(httpPort = 18089)
abstract class AbstractKafkaIT {

    protected static final String MAIN_TOPIC = "order-received";
    protected static final String RETRY_TOPIC = "order-received-order-notification-sender-retry";
    protected static final String ERROR_TOPIC = "order-received-order-notification-sender-error";
    protected static final String INVALID_TOPIC = "order-received-order-notification-sender-invalid";
    protected static final ConfluentKafkaContainer kafka = new ConfluentKafkaContainer("confluentinc/cp-kafka:latest");

    static {
        kafka.start();
        Runtime.getRuntime().addShutdownHook(new Thread(kafka::stop));
    }

    @Autowired
    protected KafkaConsumer<String, byte[]> testConsumer;
    @Autowired
    protected KafkaProducer<String, byte[]> testProducer;
    @Autowired
    protected TestConsumerAspect testConsumerAspect;

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("chs.kafka.api.url", () -> "http://localhost:18089");
        registry.add("internal.private.api.url", () -> "http://localhost:18089");
        registry.add("internal.api.url", () -> "http://localhost:18089");
        registry.add("internal.api-url", () -> "http://localhost:18089");
        registry.add("kafka.consumer.retry.max-attempts", () -> 5);
        registry.add("kafka.consumer.retry.backoff-delay", () -> 100);
    }

    @BeforeEach
    void setup() {
        testConsumerAspect.resetLatch();
        testConsumer.poll(Duration.ofMillis(1000));
    }

    protected static int recordsPerTopic(ConsumerRecords<?, ?> records, String topic) {
        return Iterables.size(records.records(topic));
    }

    protected static <T> byte[] writePayloadToBytes(T data, Class<T> type) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Encoder encoder = EncoderFactory.get().directBinaryEncoder(outputStream, null);
            DatumWriter<T> writer = new ReflectDatumWriter<>(type);
            writer.write(data, encoder);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}