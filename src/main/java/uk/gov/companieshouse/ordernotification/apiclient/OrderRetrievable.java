package uk.gov.companieshouse.ordernotification.apiclient;

import uk.gov.companieshouse.ordernotification.exception.OrdersResponseException;

public interface OrderRetrievable {

    OrdersApiWrappable getOrderData(String orderUri) throws OrdersResponseException;
}
