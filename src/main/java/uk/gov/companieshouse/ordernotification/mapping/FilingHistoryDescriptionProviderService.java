package uk.gov.companieshouse.ordernotification.mapping;

import static uk.gov.companieshouse.ordernotification.OrderNotificationApplication.NAMESPACE;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import uk.gov.companieshouse.logging.Logger;
import uk.gov.companieshouse.logging.LoggerFactory;

@Service
public class FilingHistoryDescriptionProviderService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NAMESPACE);
    private static final String FILING_HISTORY_DESCRIPTIONS_FILEPATH = "api-enumerations/filing_history_descriptions.yml";
    private static final String FILING_HISTORY_DESCRIPTION_KEY = "description";
    private static final String LOG_MESSAGE_FILE_KEY = "file";
    public static final String DESCRIPTION_LOG_KEY = "description_key";

    private final Map<String, String> filingHistoryDescriptions;
    private final String dateFormat;

    @Autowired
    public FilingHistoryDescriptionProviderService(@Value("${filingHistory.dateFormat}") String dateFormat) {
        this(FILING_HISTORY_DESCRIPTIONS_FILEPATH, dateFormat);
    }

    public FilingHistoryDescriptionProviderService(final String filingHistoryDescriptionsFile, String dateFormat) {
        this.dateFormat = dateFormat;
        filingHistoryDescriptions = loadFilingHistoryDescriptionsFromClasspath(filingHistoryDescriptionsFile);
    }

    /**
     * Fetches the specified key from the filing history enumerations and replaces the variables with the ones in the
     * filingHistoryDescriptionValues. It strips out all asterisks in description. If descriptionKey is null, null is returned. If
     * the descriptionKey is not found in the filing history enumeration, the provided descriptionKey is returned. If
     * filingHistoryDescriptionValues is null the description found in filing history enumeration is returned (if available).
     *
     * @param descriptionKey                 the key to fetch from the filing history enumerations
     * @param filingHistoryDescriptionValues the map of the description values to replace in the description
     * @return the formatted filing history description
     */
    public String mapFilingHistoryDescription(String descriptionKey, Map<String, Object> filingHistoryDescriptionValues) {
        if (filingHistoryDescriptions.isEmpty()) {
            return null;
        }
        String description = getFilingHistoryDescriptionWithKey(descriptionKey);
        if (filingHistoryDescriptionValues == null) {
            return description == null ? null : description.replace("*", "");
        } else if (filingHistoryDescriptionValues.containsKey(FILING_HISTORY_DESCRIPTION_KEY)) {
            return (String) filingHistoryDescriptionValues.get(FILING_HISTORY_DESCRIPTION_KEY);
        } else {
            final StringBuilder sb = new StringBuilder(description);
            replaceAll(sb, "*", "");
            filingHistoryDescriptionValues.forEach((key, value) -> {
                if (value instanceof String stringValue) {
                    replaceAll(sb, "{" + key + "}", key.contains("date") ? reformatActionDate(stringValue) : stringValue
                    );
                }
            });
            return sb.toString();
        }
    }

    private Map<String, String> loadFilingHistoryDescriptionsFromClasspath(final String filingHistoryDescriptionKey) {
        final InputStream resource = getClass().getClassLoader().getResourceAsStream(filingHistoryDescriptionKey);
        if (resource == null) {
            Map<String, Object> logMap = new HashMap<>();
            logMap.put(LOG_MESSAGE_FILE_KEY, filingHistoryDescriptionKey);
            LOGGER.error("Orders descriptions file not found", logMap);
            return Collections.emptyMap();
        }
        Map<String, String> filingHistoryDescriptionsLocal = new HashMap<>();
        try (final InputStream inputStream = getClass().getClassLoader().getResourceAsStream(filingHistoryDescriptionKey)) {
            final Yaml yaml = new Yaml();
            final Map<String, Object> filingHistoryDescriptionsRoot = yaml.load(inputStream);
            Map<?, ?> out = (Map<?, ?>) filingHistoryDescriptionsRoot.get(FILING_HISTORY_DESCRIPTION_KEY);
            if (out == null) {
                Map<String, Object> logMap = new HashMap<>();
                logMap.put(DESCRIPTION_LOG_KEY, FILING_HISTORY_DESCRIPTION_KEY);
                LOGGER.error("Filing History descriptions file not found", logMap);
                return Collections.emptyMap();
            } else {
                for (Map.Entry<?, ?> entry : out.entrySet()) {
                    filingHistoryDescriptionsLocal.put((String) entry.getKey(), (String) entry.getValue());
                }
            }
        } catch (IOException ioe) {
            LOGGER.error(ioe);
        }
        return filingHistoryDescriptionsLocal;
    }

    private String getFilingHistoryDescriptionWithKey(String descriptionKey) {
        return filingHistoryDescriptions.getOrDefault(descriptionKey, descriptionKey);
    }

    /**
     * Reformats an action date string such as "2009-08-23" as "23 August 2009".
     *
     * @param actionDate the action date as reported from the filing history
     * @return the same date rendered for display purposes
     */
    private String reformatActionDate(final String actionDate) {
        final LocalDate parsedDate = LocalDate.parse(actionDate);
        return parsedDate.format(DateTimeFormatter.ofPattern(dateFormat));
    }

    /**
     * Replaces a specified String in a StringBuilder
     *
     * @param builder the StringBuilder
     * @param from    the String you want to replace
     * @param to      the String you want it to be replaced by
     */
    private void replaceAll(StringBuilder builder, String from, String to) {
        int index = builder.indexOf(from);
        while (index != -1) {
            builder.replace(index, index + from.length(), to);
            index += to.length();
            index = builder.indexOf(from, index);
        }
    }
}
