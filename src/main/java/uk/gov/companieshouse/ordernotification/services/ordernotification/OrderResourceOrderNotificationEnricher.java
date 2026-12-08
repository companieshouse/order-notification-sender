package uk.gov.companieshouse.ordernotification.services.ordernotification;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uk.gov.companieshouse.ordernotification.model.email.EmailSend;
import uk.gov.companieshouse.ordernotification.exception.MappingException;
import uk.gov.companieshouse.ordernotification.services.mapping.OrdersApiDetailsMapper;
import uk.gov.companieshouse.ordernotification.logging.LoggingUtils;
import uk.gov.companieshouse.ordernotification.apiclient.order.OrderRetrievable;
import uk.gov.companieshouse.ordernotification.apiclient.order.OrdersApiWrappable;
import uk.gov.companieshouse.ordernotification.apiclient.order.OrdersResponseException;

/**
 * This service does the following:
 * <ol>
 *     <li>handles order received notification</li>
 *     <li>retrieves the order (data) from the Orders API</li>
 *     <li>sends a certificate or certified copy order confirmation via the CHS Email Sender OR</li>
 *     <li>sends a MID item message to the CHD Order Consumer</li>
 * </ol>
 */
@Service
public class OrderResourceOrderNotificationEnricher implements OrderNotificationEnrichable {

    private final OrderRetrievable orderRetrievable;
    private final LoggingUtils loggingUtils;
    private final OrdersApiDetailsMapper ordersApiMapper;

    @Autowired
    public OrderResourceOrderNotificationEnricher(OrderRetrievable orderRetrievable,
        LoggingUtils loggingUtils,
        OrdersApiDetailsMapper ordersApiMapper) {
        this.orderRetrievable = orderRetrievable;
        this.loggingUtils = loggingUtils;
        this.ordersApiMapper = ordersApiMapper;
    }

    /**
     * Enriches an order received notification with an order resource fetched from the Orders API.
     *
     * @param orderUri the order responsible for triggering the notification
     */
    public EmailSend enrich(final String orderUri) throws OrdersResponseException {
        Map<String, Object> logArgs = loggingUtils.logWithOrderUri("Fetching resource for order",
            orderUri);
        OrdersApiWrappable order = orderRetrievable.getOrderData(orderUri);
        loggingUtils.getLogger().debug("Mapping order", logArgs);
        try {
            return ordersApiMapper.mapToEmailSend(order);
        } catch (IllegalArgumentException | MappingException e) {
            loggingUtils.getLogger().error("Failed to map order resource", e, logArgs);
            throw e;
        }
    }

}
