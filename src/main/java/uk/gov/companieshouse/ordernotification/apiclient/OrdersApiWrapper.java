package uk.gov.companieshouse.ordernotification.apiclient;

import uk.gov.companieshouse.api.model.order.OrdersApi;

public record OrdersApiWrapper(OrdersApi ordersApi) implements OrdersApiWrappable {

}
