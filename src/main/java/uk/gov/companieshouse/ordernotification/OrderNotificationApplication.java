package uk.gov.companieshouse.ordernotification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OrderNotificationApplication {

    public static final String NAMESPACE = "order-notification-sender";

    public static void main(String[] args) {
        SpringApplication.run(OrderNotificationApplication.class, args);
    }

}
