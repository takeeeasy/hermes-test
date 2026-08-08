package com.example.macroai.data_collection.application;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import com.example.macroai.data_collection.domain.repository.EconomicIndicatorRepository;
import com.example.macroai.data_collection.domain.service.DataCollector;
import java.time.LocalDate;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class DataCollectionService {

    private static final List<String> SERIES = List.of(
        "GDP", "CPIAUCSL", "PCEPI", "M2SL", "FEDFUNDS", "GS10");
    private static final int LAST_DAYS = 90;

    private final List<DataCollector> dataCollectors;
    private final EconomicIndicatorRepository repository;

    public DataCollectionService(List<DataCollector> dataCollectors, EconomicIndicatorRepository repository) {
        this.dataCollectors = dataCollectors;
        this.repository = repository;
    }

    @Scheduled(cron = "${collection.schedule:0 0 6 * * ?}")
    public void collectScheduledIndicators() {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(LAST_DAYS);

        for (DataCollector dataCollector : dataCollectors) {
            List<String> seriesIds = dataCollector.getDefaultSeries();
            if (seriesIds == null || seriesIds.isEmpty()) {
                seriesIds = SERIES;
            }
            for (String seriesId : seriesIds) {
                List<EconomicIndicator> indicators = dataCollector.collect(seriesId, startDate, endDate);
                List<EconomicIndicator> newIndicators = indicators.stream()
                    .filter(indicator -> !repository.existsBySeriesIdAndObservationDate(
                        indicator.getSeriesId(), indicator.getObservationDate()))
                    .toList();
                if (!newIndicators.isEmpty()) {
                    repository.saveAll(newIndicators);
                }
            }
        }
    }
}
