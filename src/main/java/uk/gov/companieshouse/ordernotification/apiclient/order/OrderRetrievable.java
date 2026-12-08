package uk.gov.companieshouse.ordernotification.apiclient.order;

public interface OrderRetrievable {
    OrdersApiWrappable getOrderData(String orderUri) throws OrdersResponseException;
}
