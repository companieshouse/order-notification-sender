package uk.gov.companieshouse.ordernotification.services;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.apiclient.OrderRetrievable;
import uk.gov.companieshouse.ordernotification.apiclient.OrdersApiWrappable;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;
import uk.gov.companieshouse.ordernotification.mapping.OrdersApiDetailsMapper;
import uk.gov.companieshouse.ordernotification.model.EmailSend;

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

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    private final OrderRetrievable orderRetrievable;
    private final OrdersApiDetailsMapper ordersApiMapper;

    @Autowired
    public OrderResourceOrderNotificationEnricher(OrderRetrievable orderRetrievable,
            OrdersApiDetailsMapper ordersApiMapper) {
        this.orderRetrievable = orderRetrievable;
        this.ordersApiMapper = ordersApiMapper;
    }

    /**
     * Enriches an order received notification with an order resource fetched from the Orders API.
     *
     * @param orderUri the order responsible for triggering the notification
     */
    public EmailSend enrich(final String orderUri) {
        OrdersApiWrappable order = orderRetrievable.getOrderData(orderUri);
        LOGGER.debug("Mapping order", DataMapHolder.getLogMap());
        return ordersApiMapper.mapToEmailSend(order);
    }

}
