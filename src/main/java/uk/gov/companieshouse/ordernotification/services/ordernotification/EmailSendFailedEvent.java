package uk.gov.companieshouse.ordernotification.services.ordernotification;

import uk.gov.companieshouse.ordernotification.model.event.EventSourceRetrievable;
import uk.gov.companieshouse.ordernotification.model.event.OrderIdentifiable;

import java.util.Objects;

/**
 * Raised if an error occurs when publishing an email message.
 */
public class EmailSendFailedEvent implements EventSourceRetrievable {

    private final OrderIdentifiable eventSource;

    public EmailSendFailedEvent(OrderIdentifiable eventSource) {
        this.eventSource = eventSource;
    }

    public OrderIdentifiable getEventSource() {
        return eventSource;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EmailSendFailedEvent that = (EmailSendFailedEvent) o;
        return Objects.equals(eventSource, that.eventSource);
    }

    @Override
    public int hashCode() {
        return Objects.hash(eventSource);
    }
}
