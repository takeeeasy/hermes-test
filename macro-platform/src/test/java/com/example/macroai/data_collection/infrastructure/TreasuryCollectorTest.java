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
    "spring.datasource.url=jdbc:h2:mem:treasurytest;MODE=PostgreSQL;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false",
    "treasury.base-url=https://api.fiscaldata.treasury.gov/services/api/fiscal_service"
})
class TreasuryCollectorTest {

    private static final String BASE_URL = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service";

    private MockRestServiceServer mockServer;
    private TreasuryCollector treasuryCollector;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        treasuryCollector = new TreasuryCollector(builder, BASE_URL);
    }

    @Test
    void collectsAndParsesTgaObservations() {
        String expectedUrl = BASE_URL + "/v2/accounting/od/slgts"
            + "?fields=record_date,close_today_bal"
            + "&filter=record_date:gte:2024-01-01,record_date:lte:2024-01-31"
            + "&page%5Bsize%5D=10000&sort=-record_date";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withSuccess(TGA_JSON, MediaType.APPLICATION_JSON));

        List<EconomicIndicator> indicators = treasuryCollector.collect(
            "TGA", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(1, indicators.size());
        EconomicIndicator first = indicators.get(0);
        assertEquals("TGA", first.getSeriesId());
        assertEquals("TREASURY", first.getSource());
        assertEquals("USD", first.getUnits());
        assertEquals("DAILY", first.getFrequency());
        assertEquals(LocalDate.of(2024, 1, 15), first.getObservationDate());
        assertEquals(0, new BigDecimal("123456789.12").compareTo(first.getValue()));
        assertNotNull(first.getRawPayload());
        mockServer.verify();
    }

    @Test
    void collectsAndParsesRatesObservations() {
        String expectedUrl = BASE_URL + "/v2/accounting/od/avg_interest_rates"
            + "?fields=record_date,security_desc,avg_interest_rate_amt"
            + "&filter=record_date:gte:2024-01-01,record_date:lte:2024-01-31"
            + "&page%5Bsize%5D=10000&sort=-record_date";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withSuccess(RATES_JSON, MediaType.APPLICATION_JSON));

        List<EconomicIndicator> indicators = treasuryCollector.collect(
            "RATES", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(1, indicators.size());
        EconomicIndicator first = indicators.get(0);
        assertEquals("RATES", first.getSeriesId());
        assertEquals("PERCENT", first.getUnits());
        assertEquals(0, new BigDecimal("4.85").compareTo(first.getValue()));
        mockServer.verify();
    }

    @Test
    void returnsEmptyListOnApiError() {
        String expectedUrl = BASE_URL + "/v2/accounting/od/slgts"
            + "?fields=record_date,close_today_bal"
            + "&filter=record_date:gte:2024-01-01,record_date:lte:2024-01-31"
            + "&page%5Bsize%5D=10000&sort=-record_date";
        mockServer.expect(requestTo(expectedUrl))
            .andRespond(withServerError());

        List<EconomicIndicator> indicators = treasuryCollector.collect(
            "TGA", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(0, indicators.size());
    }

    @Test
    void unknownSeriesIdReturnsEmpty() {
        List<EconomicIndicator> indicators = treasuryCollector.collect(
            "UNKNOWN", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31));

        assertEquals(0, indicators.size());
        mockServer.verify();
    }

    @Test
    void getSourceCodeReturnsTreasury() {
        assertEquals("TREASURY", treasuryCollector.getSourceCode());
    }

    private static final String TGA_JSON = """
        {
          "data": [
            {"record_date": "2024-01-15", "close_today_bal": "123456789.12"},
            {"record_date": "2024-01-14", "close_today_bal": "."}
          ]
        }
        """;

    private static final String RATES_JSON = """
        {
          "data": [
            {"record_date": "2024-01-15", "security_desc": "Treasury Bills", "avg_interest_rate_amt": "4.85"}
          ]
        }
        """;
}
