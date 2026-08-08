package com.example.macroai.data_collection.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import com.example.macroai.data_collection.domain.repository.EconomicIndicatorRepository;
import com.example.macroai.data_collection.domain.service.DataCollector;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:dctest;MODE=PostgreSQL;NON_KEYWORDS=VALUE",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.flyway.enabled=false"
})
class DataCollectionServiceTest {

    @MockBean(name = "fredCollector")
    private DataCollector dataCollector;

    @MockBean(name = "blsCollector")
    private DataCollector blsCollector;

    @MockBean(name = "beaCollector")
    private DataCollector beaCollector;

    @MockBean(name = "treasuryCollector")
    private DataCollector treasuryCollector;

    @Autowired
    private DataCollectionService dataCollectionService;

    @Autowired
    private EconomicIndicatorRepository repository;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void savesNewIndicatorsFromCollector() {
        EconomicIndicator gdp = indicator("GDP", LocalDate.of(2024, 1, 1), "27349.0");
        mockCollect(gdp);

        dataCollectionService.collectScheduledIndicators();

        assertThat(repository.findBySeriesId("GDP")).hasSize(1);
    }

    @Test
    void skipsIndicatorsThatAlreadyExist() {
        EconomicIndicator gdp = indicator("GDP", LocalDate.of(2024, 1, 1), "27349.0");
        repository.save(gdp);
        mockCollect(gdp);

        dataCollectionService.collectScheduledIndicators();

        assertThat(repository.findBySeriesId("GDP")).hasSize(1);
    }

    @Test
    void savesOnlyNewRecordsWhenCollectorReturnsMix() {
        EconomicIndicator existing = indicator("GDP", LocalDate.of(2024, 1, 1), "27349.0");
        repository.save(existing);
        EconomicIndicator newGdp = indicator("GDP", LocalDate.of(2024, 1, 15), "27400.1");
        EconomicIndicator cpi = indicator("CPIAUCSL", LocalDate.of(2024, 1, 1), "309.685");

        when(dataCollector.collect(anyString(), any(), any())).thenAnswer(invocation -> {
            String seriesId = invocation.getArgument(0);
            if ("GDP".equals(seriesId)) {
                return List.of(existing, newGdp);
            }
            if ("CPIAUCSL".equals(seriesId)) {
                return List.of(cpi);
            }
            return List.of();
        });

        dataCollectionService.collectScheduledIndicators();

        assertThat(repository.findBySeriesId("GDP")).hasSize(2);
        assertThat(repository.findBySeriesId("CPIAUCSL")).hasSize(1);
        assertThat(repository.findBySeriesId("PCEPI")).isEmpty();
    }

    private void mockCollect(EconomicIndicator indicator) {
        when(dataCollector.collect(anyString(), any(), any())).thenAnswer(invocation -> {
            String seriesId = invocation.getArgument(0);
            if (seriesId.equals(indicator.getSeriesId())) {
                return List.of(indicator);
            }
            return List.of();
        });
    }

    private EconomicIndicator indicator(String seriesId, LocalDate observationDate, String value) {
        EconomicIndicator indicator = new EconomicIndicator();
        indicator.setSeriesId(seriesId);
        indicator.setValue(new BigDecimal(value));
        indicator.setObservationDate(observationDate);
        indicator.setSource("FRED");
        indicator.setSeasonallyAdjusted(false);
        indicator.setCollectedAt(LocalDate.of(2024, 1, 1).atStartOfDay());
        return indicator;
    }
}
