//package uk.gov.companieshouse.ordernotification.config;
//
//import java.util.List;
//import java.util.Map;
//import java.util.concurrent.ExecutionException;
//import org.apache.kafka.clients.admin.Admin;
//import org.apache.kafka.clients.admin.AdminClientConfig;
//import org.apache.kafka.clients.admin.NewTopic;
//import org.springframework.beans.factory.InitializingBean;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Component;
//import org.testcontainers.kafka.KafkaContainer;
//import uk.gov.companieshouse.ordernotification.kafka.KafkaTopics;
//
//@Component
//public class KafkaTopicInitialiser implements InitializingBean {
//
//    private KafkaContainer kafka;
//    private KafkaTopics kafkaTopics;
//
//    @Override
//    public void afterPropertiesSet() throws ExecutionException, InterruptedException {
//        try (Admin admin = Admin.create(
//            Map.<String, Object>of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers()))) {
//            admin.createTopics(List.of(
//                new NewTopic(kafkaTopics.getEmailSend(), 1, (short) 1),
//                new NewTopic(kafkaTopics.getOrderReceived(), 1, (short) 1),
//                new NewTopic(kafkaTopics.getOrderReceivedRetry(), 1, (short) 1),
//                new NewTopic(kafkaTopics.getOrderReceivedError(), 1, (short) 1))).all().get();
//        }
//    }
//
//    @Autowired
//    public void setKafka(KafkaContainer kafka) {
//        this.kafka = kafka;
//    }
//
//    @Autowired
//    public void setKafkaTopics(KafkaTopics kafkaTopics) {
//        this.kafkaTopics = kafkaTopics;
//    }
//}
