package uk.gov.companieshouse.ordernotification.config;

import consumer.deserialization.AvroDeserializer;
import consumer.serialization.AvroSerializer;
import email.email_send;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import org.apache.avro.specific.SpecificRecord;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Scope;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.test.utils.ContainerTestUtils;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import uk.gov.companieshouse.itemgroupprocessedsend.ItemGroupProcessedSend;
import uk.gov.companieshouse.kafka.exceptions.SerializationException;
import uk.gov.companieshouse.kafka.serialization.SerializerFactory;
import uk.gov.companieshouse.ordernotification.kafka.consumer.MessageDeserialiser;
import uk.gov.companieshouse.ordernotification.kafka.consumer.itemgroupprocessedsend.ItemGroupProcessedSendConsumerAspect;
import uk.gov.companieshouse.ordernotification.kafka.consumer.itemgroupprocessedsend.ItemGroupProcessedSendHandler;
import uk.gov.companieshouse.ordernotification.kafka.consumer.itemgroupprocessedsend.ItemGroupProcessedSendNonretryableExceptionThrower;
import uk.gov.companieshouse.orders.OrderReceived;
import uk.gov.companieshouse.ordernotification.kafka.KafkaTopics;

@TestConfiguration
public class ItemGroupProcessedSendTestConfig {

    private static final DockerImageName KAFKA_IMAGE = DockerImageName.parse("apache/kafka:4.1.1");
    private static final Duration ASSIGNMENT_TIMEOUT = Duration.ofSeconds(30);

    @Bean(initMethod = "start", destroyMethod = "stop")
    KafkaContainer kafkaContainer() {
        return new KafkaContainer(KAFKA_IMAGE);
    }

    @Bean
    DynamicPropertyRegistrar kafkaBootstrapServersProperty(KafkaContainer kafkaContainer) {
        return registry -> registry.add("spring.kafka.bootstrap-servers", kafkaContainer::getBootstrapServers);
    }

    @Bean
    ApplicationListener<ApplicationReadyEvent> awaitListenerAssignment(KafkaListenerEndpointRegistry registry) {
        return event -> registry.getListenerContainers().stream()
            .filter(MessageListenerContainer::isRunning)
            .forEach(container -> ContainerTestUtils.waitForAssignment(container,
                container.getContainerProperties().getTopics().length));
    }

    @Bean
    @DependsOn("kafkaTopicInitialiser")
    KafkaConsumer<String, email_send> emailSendConsumer(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
        KafkaTopics kafkaTopics) {
        Map<String, Object> props = KafkaTestUtils.consumerProps(bootstrapServers, UUID.randomUUID().toString(), true);
        KafkaConsumer<String, email_send> kafkaConsumer = new KafkaConsumer<>(props,
                new StringDeserializer(),
                new MessageDeserialiser<>(email_send.class));

        subscribeAndAwaitAssignment(kafkaConsumer, kafkaTopics.getEmailSend());
        return kafkaConsumer;
    }

    @Bean
    @DependsOn("kafkaTopicInitialiser")
    KafkaConsumer<String, OrderReceived> orderReceivedRetryConsumer(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers,
        KafkaTopics kafkaTopics) {
        Map<String, Object> props = KafkaTestUtils.consumerProps(bootstrapServers, UUID.randomUUID().toString(), true);
        KafkaConsumer<String, OrderReceived> kafkaConsumer = new KafkaConsumer<>(props,
                new StringDeserializer(),
                new MessageDeserialiser<>(OrderReceived.class));
        subscribeAndAwaitAssignment(kafkaConsumer, kafkaTopics.getOrderReceivedRetry());
        return kafkaConsumer;
    }

    @Bean
    KafkaProducer<String, OrderReceived> orderReceivedProducer(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        return createProducer(bootstrapServers, OrderReceived.class);
    }

    private <T extends SpecificRecord> KafkaProducer<String, T> createProducer(String bootstrapServers, Class<T> type) {
        Map<String, Object> config = new HashMap<>();
        config.put(ProducerConfig.ACKS_CONFIG, "all");
        config.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        return new KafkaProducer<>(config, new StringSerializer(), (topic, data) -> {
            try {
                return new SerializerFactory().getSpecificRecordSerializer(type).toBinary(data); //creates a leading space
            } catch (SerializationException e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Bean
    @Scope("prototype")
    KafkaConsumer<String, email_send> myConsumer(@Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, MessageDeserialiser.class);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, ""+new Random().nextInt());
        return new KafkaConsumer<>(props, new StringDeserializer(), new MessageDeserialiser<>(email_send.class));
    }

    @Bean
    KafkaProducer<String, ItemGroupProcessedSend> itemGroupProcessedSendProducer(
        @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers) {
        return createProducer(bootstrapServers, ItemGroupProcessedSend.class);
    }

    @Bean
    KafkaConsumer<String, ItemGroupProcessedSend> testConsumer(
        @Value("${spring.kafka.bootstrap-servers}") String bootstrapServers, KafkaTopics kafkaTopics) {
        final Map<String, Object> properties = new HashMap<>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, AvroSerializer.class);
        properties.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, StringDeserializer.class);
        properties.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, AvroDeserializer.class);
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, "false");
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, UUID.randomUUID().toString());
        KafkaConsumer<String, ItemGroupProcessedSend> kafkaConsumer = new KafkaConsumer<>(
            properties,
            new StringDeserializer(),
            new AvroDeserializer<>(ItemGroupProcessedSend.class));
        subscribeAndAwaitAssignment(kafkaConsumer, kafkaTopics.getItemGroupProcessedSend(),
            kafkaTopics.getItemGroupProcessedSend() + "-retry", kafkaTopics.getItemGroupProcessedSend() + "-error",
            kafkaTopics.getItemGroupProcessedSend() + "-invalid");
        return kafkaConsumer;
    }

    @Bean
    @Primary
    public ItemGroupProcessedSendHandler getItemGroupProcessedSendHandler() {
        return new ItemGroupProcessedSendNonretryableExceptionThrower();
    }

    @Bean
    CountDownLatch latch(@Value("${steps}") int steps) {
        return new CountDownLatch(steps);
    }

    @Bean
    ItemGroupProcessedSendConsumerAspect itemGroupProcessedSendConsumerAspect(CountDownLatch latch) {
        return new ItemGroupProcessedSendConsumerAspect(latch);
    }

    private void subscribeAndAwaitAssignment(KafkaConsumer<?, ?> consumer, String... topics) {
        consumer.subscribe(List.of(topics));
        final long deadline = System.nanoTime() + ASSIGNMENT_TIMEOUT.toNanos();
        while (consumer.assignment().isEmpty()) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("Timed out waiting for partition assignment on " + List.of(topics));
            }
            consumer.poll(Duration.ofMillis(100));
        }
    }
}
