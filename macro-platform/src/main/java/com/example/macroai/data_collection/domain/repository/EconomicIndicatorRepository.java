package com.example.macroai.data_collection.domain.repository;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EconomicIndicatorRepository extends JpaRepository<EconomicIndicator, Long> {

    List<EconomicIndicator> findBySeriesId(String seriesId);

    boolean existsBySeriesIdAndObservationDate(String seriesId, LocalDate observationDate);

    List<EconomicIndicator> findBySeriesIdAndObservationDateBetween(
        String seriesId, LocalDate start, LocalDate end);
}
