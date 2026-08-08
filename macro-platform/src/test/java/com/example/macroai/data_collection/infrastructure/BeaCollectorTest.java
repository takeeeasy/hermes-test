package com.example.macroai.data_collection.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:beatest;MODE=PostgreSQL;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "bea.api-key=test-api-key",
    "bea.base-url=https://apps.bea.gov/api/data"
})
class BeaCollectorTest {

    private static final String BASE_URL = "https://apps.bea.gov/api/data";

    private MockRestServiceServer mockServer;
    private BeaCollector beaCollector;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        beaCollector = new BeaCollector(builder, "test-api-key", BASE_URL);
    }

    @Test
    void collectsAndParsesObservations() {
        String expectedUrl = BASE_URL
            + "?UserID=test-api-key&Method=GetData&DatasetName=NIPA&TableName=T10105"
            + "&Year=2024&ResultFormat=json";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withSuccess(BEA_JSON, MediaType.APPLICATION_JSON));

        List<EconomicIndicator> indicators = beaCollector.collect(
            "NIPA:T10105", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(1, indicators.size());
        EconomicIndicator first = indicators.get(0);
        assertEquals("NIPA:T10105", first.getSeriesId());
        assertEquals("BEA", first.getSource());
        assertEquals("QUARTERLY", first.getFrequency());
        assertEquals(LocalDate.of(2024, 1, 1), first.getObservationDate());
        assertEquals(0, new BigDecimal("27349.0").compareTo(first.getValue()));
        assertNotNull(first.getRawPayload());
        mockServer.verify();
    }

    @Test
    void returnsEmptyListOnApiError() {
        String expectedUrl = BASE_URL
            + "?UserID=test-api-key&Method=GetData&DatasetName=NIPA&TableName=T10105"
            + "&Year=2024&ResultFormat=json";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withServerError());

        List<EconomicIndicator> indicators = beaCollector.collect(
            "NIPA:T10105", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(0, indicators.size());
    }

    @Test
    void getSourceCodeReturnsBea() {
        assertEquals("BEA", beaCollector.getSourceCode());
    }

    @Test
    void invalidSeriesIdReturnsEmpty() {
        List<EconomicIndicator> indicators = beaCollector.collect(
            "invalid", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(0, indicators.size());
        mockServer.verify();
    }

    private static final String BEA_JSON = """
        {
          "BEAAPI": {
            "Results": {
              "Data": [
                {"TableName": "T10105", "LineNumber": "1", "SeriesCode": "A191RL", "DataValue": "27,349.0", "TimePeriod": "2024Q1", "NoteRef": "T10105"},
                {"TableName": "T10105", "LineNumber": "1", "SeriesCode": "A191RL", "DataValue": ".", "TimePeriod": "2024Q2", "NoteRef": "T10105"}
              ]
            }
          }
        }
        """;
}
