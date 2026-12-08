package uk.gov.companieshouse.ordernotification.model.event;

/**
 * An event that refers to another event.
 */
public interface EventSourceRetrievable {
    OrderIdentifiable getEventSource();
}
