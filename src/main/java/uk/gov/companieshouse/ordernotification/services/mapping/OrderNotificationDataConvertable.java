package uk.gov.companieshouse.ordernotification.services.mapping;

import uk.gov.companieshouse.api.model.order.OrdersApi;
import uk.gov.companieshouse.api.model.order.item.BaseItemApi;
import uk.gov.companieshouse.ordernotification.model.email.OrderNotificationEmailData;

public interface OrderNotificationDataConvertable {
    void mapOrder(OrdersApi ordersApi);
    void mapCertificate(BaseItemApi certificate);
    void mapCertifiedCopy(BaseItemApi certifiedCopy);
    void mapMissingImageDelivery(BaseItemApi missingImageDelivery);
    OrderNotificationEmailData getEmailData();
}
