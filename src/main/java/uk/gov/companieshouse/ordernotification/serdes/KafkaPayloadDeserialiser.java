package uk.gov.companieshouse.ordernotification.serdes;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.io.IOException;
import org.apache.avro.AvroRuntimeException;
import org.apache.avro.io.DatumReader;
import org.apache.avro.io.Decoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.reflect.ReflectDatumReader;
import org.apache.kafka.common.serialization.Deserializer;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;
import uk.gov.companieshouse.ordernotification.exception.InvalidPayloadException;
import uk.gov.companieshouse.ordernotification.logging.DataMapHolder;
import uk.gov.companieshouse.orders.OrderReceived;

public class KafkaPayloadDeserialiser implements Deserializer<OrderReceived> {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);

    @Override
    public OrderReceived deserialize(String topic, byte[] data) {
        if (data == null) {
            throw new InvalidPayloadException(
                    "Invalid payload: null record value (tombstone) received on topic: [%s]".formatted(topic));
        }
        try {
            Decoder decoder = DecoderFactory.get().binaryDecoder(data, null);
            DatumReader<OrderReceived> reader = new ReflectDatumReader<>(OrderReceived.class);
            return reader.read(null, decoder);
        } catch (IOException | AvroRuntimeException ex) {
            LOGGER.error("Error deserialising message payload", ex, DataMapHolder.getLogMap());
            throw new InvalidPayloadException("Invalid payload was provided", ex);
        }
    }
}
