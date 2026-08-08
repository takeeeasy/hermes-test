package com.example.macroai.data_collection.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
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
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:blstest;MODE=PostgreSQL;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "bls.api-key=test-api-key",
    "bls.base-url=https://api.bls.gov/publicAPI/v2"
})
class BlsCollectorTest {

    private static final String BASE_URL = "https://api.bls.gov/publicAPI/v2";

    private MockRestServiceServer mockServer;
    private BlsCollector blsCollector;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        blsCollector = new BlsCollector(builder, "test-api-key", BASE_URL);
    }

    @Test
    void collectsAndParsesObservations() {
        mockServer.expect(requestTo(BASE_URL + "/timedataapi/v1/timeseries"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess(BLS_JSON, MediaType.APPLICATION_JSON));

        List<EconomicIndicator> indicators = blsCollector.collect(
            "CUUR0000SA0", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(1, indicators.size());
        EconomicIndicator first = indicators.get(0);
        assertEquals("CUUR0000SA0", first.getSeriesId());
        assertEquals("BLS", first.getSource());
        assertEquals("INDEX", first.getUnits());
        assertEquals("MONTHLY", first.getFrequency());
        assertEquals(LocalDate.of(2024, 1, 1), first.getObservationDate());
        assertEquals(0, new BigDecimal("309.685").compareTo(first.getValue()));
        assertNotNull(first.getRawPayload());
        mockServer.verify();
    }

    @Test
    void returnsEmptyListOnApiError() {
        mockServer.expect(requestTo(BASE_URL + "/timedataapi/v1/timeseries"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withServerError());

        List<EconomicIndicator> indicators = blsCollector.collect(
            "CUUR0000SA0", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(0, indicators.size());
    }

    @Test
    void getSourceCodeReturnsBls() {
        assertEquals("BLS", blsCollector.getSourceCode());
    }

    @Test
    void getDefaultSeriesReturnsExpectedList() {
        assertEquals(List.of("CUUR0000SA0", "SUUR0000SA0", "LNS14000000", "CES0000000001"),
            blsCollector.getDefaultSeries());
    }

    private static final String BLS_JSON = """
        {
          "status": "REQUEST_SUCCEEDED",
          "Results": {
            "series": [
              {
                "seriesID": "CUUR0000SA0",
                "data": [
                  {"year": "2024", "period": "M01", "value": "309.685", "latest": "true"},
                  {"year": "2024", "period": "M02", "value": ".", "latest": "false"}
                ]
              }
            ]
          }
        }
        """;
}
