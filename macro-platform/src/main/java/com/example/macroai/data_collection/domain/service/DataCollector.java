package com.example.macroai.data_collection.domain.service;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import java.time.LocalDate;
import java.util.List;

public interface DataCollector {

    List<EconomicIndicator> collect(String seriesId, LocalDate startDate, LocalDate endDate);

    default String getSourceCode() {
        return "UNKNOWN";
    }

    default List<String> getDefaultSeries() {
        return List.of();
    }
}
