package uk.gov.companieshouse.ordernotification.apiclient;

public interface OrderRetrievable {

    OrdersApiWrappable getOrderData(String orderUri) throws OrdersResponseException;
}
