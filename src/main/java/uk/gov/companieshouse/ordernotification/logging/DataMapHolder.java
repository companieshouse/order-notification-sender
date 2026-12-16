package uk.gov.companieshouse.ordernotification.logging;

import java.util.Map;

import uk.gov.companieshouse.logging.util.DataMap.Builder;

public class DataMapHolder {

    private static final ThreadLocal<Builder> DATAMAP_BUILDER
            = ThreadLocal.withInitial(() -> new Builder().orderId("uninitialised"));

    public static void initialise(String orderId) {
        DATAMAP_BUILDER.get().orderId(orderId);
    }

    private DataMapHolder() {
    }

    public static void clear() {
        DATAMAP_BUILDER.remove();
    }

    public static Builder get() {
        return DATAMAP_BUILDER.get();
    }

    public static Map<String, Object> getLogMap() {
        return DATAMAP_BUILDER.get()
                .build()
                .getLogMap();
    }

    public static String getOrderId() {
        return (String) getLogMap().get("order_id");
    }
}