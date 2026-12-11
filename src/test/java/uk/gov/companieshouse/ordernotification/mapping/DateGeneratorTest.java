package uk.gov.companieshouse.ordernotification.mapping;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import uk.gov.companieshouse.ordernotification.mapping.DateGenerator;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class DateGeneratorTest {

    @Test
    void testGenerateDate() {
        //given
        DateGenerator generator = new DateGenerator();

        //when
        LocalDateTime actual = generator.generate();

        //then
        assertNotNull(actual);
    }
}
