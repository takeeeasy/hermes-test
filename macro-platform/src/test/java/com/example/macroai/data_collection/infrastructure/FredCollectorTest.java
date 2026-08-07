package com.example.macroai.data_collection.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
    "spring.datasource.url=jdbc:h2:mem:fredtest;MODE=PostgreSQL;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "fred.api-key=test-api-key",
    "fred.base-url=https://api.stlouisfed.org/fred"
})
class FredCollectorTest {

    private static final String BASE_URL = "https://api.stlouisfed.org/fred";

    private MockRestServiceServer mockServer;
    private FredCollector fredCollector;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        fredCollector = new FredCollector(builder, "test-api-key", BASE_URL);
    }

    @Test
    void collectsAndParsesObservations() {
        String expectedUrl = BASE_URL + "/series/observations"
            + "?series_id=GDP&api_key=test-api-key&file_type=json"
            + "&observation_start=2024-01-01&observation_end=2024-01-31";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withSuccess(FRED_JSON, MediaType.APPLICATION_JSON));

        List<EconomicIndicator> indicators = fredCollector.collect(
            "GDP", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(2, indicators.size());
        EconomicIndicator first = indicators.get(0);
        assertEquals("GDP", first.getSeriesId());
        assertEquals(LocalDate.of(2024, 1, 1), first.getObservationDate());
        assertEquals(0, new BigDecimal("27349.0").compareTo(first.getValue()));
        assertEquals("lin", first.getUnits());
        assertEquals("FRED", first.getSource());
        assertEquals(false, first.isSeasonallyAdjusted());
        mockServer.verify();
    }

    @Test
    void returnsEmptyListOnApiError() {
        mockServer.expect(requestTo(BASE_URL + "/series/observations"
            + "?series_id=GDP&api_key=test-api-key&file_type=json"
            + "&observation_start=2024-01-01&observation_end=2024-01-31"))
            .andRespond(withServerError());

        List<EconomicIndicator> indicators = fredCollector.collect(
            "GDP", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(0, indicators.size());
    }

    private static final String FRED_JSON = """
        {
          "realtime_start": "2024-01-01",
          "realtime_end": "2024-12-31",
          "observation_start": "2024-01-01",
          "observation_end": "2024-01-31",
          "units": "lin",
          "output_type": 1,
          "file_type": "json",
          "order_by": "observation_date",
          "sort_order": "asc",
          "count": 3,
          "observations": [
            {
              "realtime_start": "2024-01-01",
              "realtime_end": "2024-12-31",
              "date": "2024-01-01",
              "value": "27349.0"
            },
            {
              "realtime_start": "2024-01-01",
              "realtime_end": "2024-12-31",
              "date": "2024-02-01",
              "value": "."
            },
            {
              "realtime_start": "2024-01-01",
              "realtime_end": "2024-12-31",
              "date": "2024-03-01",
              "value": "27518.8"
            }
          ]
        }
        """;
}
