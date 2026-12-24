package uk.gov.companieshouse.ordernotification.serdes;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.io.IOException;
import org.apache.avro.io.DatumWriter;
import org.junit.jupiter.api.Test;
import uk.gov.companieshouse.ordernotification.exception.NonRetryableException;
import uk.gov.companieshouse.orders.OrderReceived;

class KafkaPayloadSerialiserTest {

    @Test
    void shouldSerialisePayloadUsingDatumWriter() throws IOException {
        @SuppressWarnings("unchecked")
        DatumWriter<OrderReceived> writer = mock(DatumWriter.class);
        doNothing().when(writer).write(any(OrderReceived.class), any());

        KafkaPayloadSerialiser serialiser = new KafkaPayloadSerialiser() {
            @Override
            public DatumWriter<OrderReceived> getDatumWriter() {
                return writer;
            }
        };

        OrderReceived payload = new OrderReceived();
        payload.setOrderUri("/orders/123");

        byte[] result = serialiser.serialize("order-received", payload);

        assertNotNull(result);
        assertArrayEquals(new byte[0], result);
        verify(writer).write(any(OrderReceived.class), any());
    }

    @Test
    void shouldWrapIoFailureAsNonRetryableException() throws IOException {
        @SuppressWarnings("unchecked")
        DatumWriter<OrderReceived> writer = mock(DatumWriter.class);
        doThrow(new IOException("boom")).when(writer).write(any(OrderReceived.class), any());

        KafkaPayloadSerialiser serialiser = new KafkaPayloadSerialiser() {
            @Override
            public DatumWriter<OrderReceived> getDatumWriter() {
                return writer;
            }
        };
        OrderReceived payload = new OrderReceived();

        NonRetryableException exception = assertThrows(
                NonRetryableException.class,
                () -> serialiser.serialize("order-received", payload));

        assertEquals("Error serialising message payload", exception.getMessage());
    }
}
