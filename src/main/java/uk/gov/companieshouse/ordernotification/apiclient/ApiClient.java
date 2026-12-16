package uk.gov.companieshouse.ordernotification.apiclient;

import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import uk.gov.companieshouse.api.InternalApiClient;
import uk.gov.companieshouse.api.http.ApiKeyHttpClient;

@Component
public class ApiClient {

    @Bean("internalPrivateApiClientSupplier")
    public Supplier<InternalApiClient> internalPrivateApiClientSupplier(
            @Value("${internal.private.api.url}") String apiUrl,
            @Value("${internal.private.api.key}") String apiKey) {

        return () -> {
            InternalApiClient internalApiClient = new InternalApiClient(new ApiKeyHttpClient(apiKey));
            internalApiClient.setBasePath(apiUrl);
            return internalApiClient;
        };
    }

    @Bean("internalApiClientSupplier")
    Supplier<InternalApiClient> internalApiClientSupplier(
            @Value("${chs.kafka.api.key}") String apiKey,
            @Value("${chs.kafka.api.url}") String apiUrl) {
        return () -> {
            InternalApiClient internalApiClient = new InternalApiClient(new ApiKeyHttpClient(apiKey));
            internalApiClient.setBasePath(apiUrl);
            return internalApiClient;
        };
    }
}
