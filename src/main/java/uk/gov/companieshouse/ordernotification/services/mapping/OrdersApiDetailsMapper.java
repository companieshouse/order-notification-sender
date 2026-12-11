package uk.gov.companieshouse.ordernotification.services.mapping;

import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import uk.gov.companieshouse.api.model.order.OrdersApi;
import uk.gov.companieshouse.ordernotification.apiclient.OrdersApiWrappable;
import uk.gov.companieshouse.ordernotification.config.EmailConfiguration;
import uk.gov.companieshouse.ordernotification.config.MessageTypeConfigProvider;
import uk.gov.companieshouse.ordernotification.exception.MappingException;
import uk.gov.companieshouse.ordernotification.model.email.EmailSend;

/**
 * Map an {@link OrdersApi} object to an {@link EmailSend} object.
 */
@Component
public class OrdersApiDetailsMapper {

    private final DateGenerator dateGenerator;
    private final EmailConfiguration config;
    private final ObjectMapper objectMapper;
    private final OrderNotificationEmailDataBuilderFactory factory;

    public OrdersApiDetailsMapper(DateGenerator dateGenerator,
            EmailConfiguration config,
            @Qualifier("snakeCaseMapper") ObjectMapper objectMapper,
            OrderNotificationEmailDataBuilderFactory factory) {
        this.dateGenerator = dateGenerator;
        this.config = config;
        this.objectMapper = objectMapper;
        this.factory = factory;
    }

    /**
     * Delegates mapping of ordersApiWrappable to OrderNotificationEmailData to the director and then builds an EmailSend object
     * from the emailData and email configuration properties.
     *
     * @param ordersApiWrappable A wrapper interface for an OrdersApi object
     * @return EmailSend
     */
    public EmailSend mapToEmailSend(OrdersApiWrappable ordersApiWrappable) {
        OrderNotificationDataConvertable converter = factory.newConverter();
        mapDirector(ordersApiWrappable, converter);
        try {
            return buildEmail(converter, config);
        } catch (JacksonException e) {
            throw new MappingException(
                    "Failed to map order: " + ordersApiWrappable.getOrdersApi().getReference(), e);
        }
    }

    private EmailSend buildEmail(final OrderNotificationDataConvertable converter,
            final MessageTypeConfigProvider messageTypeConfigProvider) {
        EmailSend emailSend = new EmailSend();
        emailSend.setEmailAddress(config.getSenderAddress());
        emailSend.setData(objectMapper.writeValueAsString(converter.getEmailData()));
        emailSend.setMessageId(messageTypeConfigProvider.getMessageId());
        emailSend.setAppId(config.getApplicationId());
        emailSend.setMessageType(messageTypeConfigProvider.getMessageType());
        emailSend.setCreatedAt(dateGenerator.generate()
                .format(DateTimeFormatter.ofPattern(config.getDateFormat())));
        return emailSend;
    }

    private void mapDirector(final OrdersApiWrappable ordersApiWrappable, final OrderNotificationDataConvertable converter) {
        SummaryEmailDataDirector director = factory.newDirector(converter);
        director.map(ordersApiWrappable.getOrdersApi());
    }
}
