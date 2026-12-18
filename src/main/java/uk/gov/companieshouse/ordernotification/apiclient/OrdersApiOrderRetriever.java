package uk.gov.companieshouse.ordernotification.apiclient;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.net.URI;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.error.ApiErrorResponseException;
import uk.gov.companieshouse.api.handler.exception.URIValidationException;
import uk.gov.companieshouse.api.handler.order.PrivateOrderResourceHandler;
import uk.gov.companieshouse.api.model.ApiResponse;
import uk.gov.companieshouse.api.model.order.OrdersApi;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.exception.OrdersResponseException;
import uk.gov.companieshouse.ordernotification.exception.OrdersServiceException;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;

/**
 * Retrieves order data using the provided order reference number.
 */
@Service
public class OrdersApiOrderRetriever implements OrderRetrievable {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    private final Supplier<InternalApiClient> internalPrivateApiClientSupplier;

    @Autowired
    public OrdersApiOrderRetriever(@Qualifier("internalPrivateApiClientSupplier")Supplier<InternalApiClient> internalPrivateApiClientSupplier) {
        this.internalPrivateApiClientSupplier = internalPrivateApiClientSupplier;
    }

    @Override
    public OrdersApiWrappable getOrderData(String orderUri) {

        LOGGER.info("Fetching resource for order",DataMapHolder.getLogMap());

        try {
            String orderPath = getOrderPath(orderUri);
            InternalApiClient internalApiClient = internalPrivateApiClientSupplier.get();
            PrivateOrderResourceHandler privateOrderResourceHandler = internalApiClient.privateOrderResourceHandler();
            ApiResponse<OrdersApi> response = privateOrderResourceHandler.getOrder(orderPath)
                    .execute();

            OrdersApi ordersApi = response.getData();
            LOGGER.debug("Order data returned from API client", DataMapHolder.getLogMap());
            return new OrdersApiWrapper(ordersApi);
        } catch (ApiErrorResponseException exception) {
            String message = String.format("Order URI %s, API exception %s, HTTP status %d",
                    orderUri,
                    exception.getMessage(),
                    exception.getStatusCode()
            );
            if (exception.getStatusCode() != HttpStatus.NOT_FOUND.value()) {
                LOGGER.info(message, DataMapHolder.getLogMap());
                throw new OrdersResponseException(message, exception);
            } else {
                LOGGER.error(message, exception);
                throw new OrdersServiceException(message, exception);
            }
        } catch (URIValidationException exception) {
            LOGGER.error("Unrecognised URI pattern", exception, DataMapHolder.getLogMap());
            throw new OrdersServiceException("Unrecognised uri pattern: " + orderUri, exception);
        } catch (IllegalArgumentException exception) {
            LOGGER.error("Invalid order URI", exception, DataMapHolder.getLogMap());
            throw new OrdersServiceException("Unrecognised uri pattern: " + orderUri, exception);
        }
    }

    private String getOrderPath(String orderUri) {
        String path = URI.create(orderUri).getPath();
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Invalid order URI: " + orderUri);
        }
        return path;
    }
}
