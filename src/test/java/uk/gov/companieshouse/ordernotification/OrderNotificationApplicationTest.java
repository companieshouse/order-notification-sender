package uk.gov.companieshouse.ordernotification;

import static org.mockito.Mockito.times;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;

class OrderNotificationApplicationTest {

    @Test
    void shouldRunSpringApplication() {
        String[] args = {"--spring.main.web-application-type=none"};

        try (MockedStatic<SpringApplication> springApplication = Mockito.mockStatic(SpringApplication.class)) {
            OrderNotificationApplication.main(args);
            springApplication.verify(() -> SpringApplication.run(OrderNotificationApplication.class, args), times(1));
        }
    }
}
