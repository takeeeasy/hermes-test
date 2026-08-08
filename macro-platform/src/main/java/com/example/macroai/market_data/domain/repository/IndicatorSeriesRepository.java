package com.example.macroai.market_data.domain.repository;

import com.example.macroai.market_data.domain.model.IndicatorSeries;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IndicatorSeriesRepository extends JpaRepository<IndicatorSeries, Long> {

    List<IndicatorSeries> findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
        String indicatorCode, OffsetDateTime start, OffsetDateTime end);

    Optional<IndicatorSeries> findFirstByIndicatorCodeOrderByObservedAtDesc(String indicatorCode);

    @Query("select max(s.observedAt) from IndicatorSeries s where s.indicatorCode = :code")
    Optional<OffsetDateTime> findMaxObservedAt(@Param("code") String code);
}
