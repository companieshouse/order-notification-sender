package uk.gov.companieshouse.ordernotification.services.ordernotification;

/**
 * An event that refers to another event.
 */
public interface EventSourceRetrievable {
    OrderIdentifiable getEventSource();
}
