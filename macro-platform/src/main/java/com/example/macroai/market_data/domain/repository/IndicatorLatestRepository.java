package com.example.macroai.market_data.domain.repository;

import com.example.macroai.market_data.domain.model.IndicatorLatest;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IndicatorLatestRepository extends JpaRepository<IndicatorLatest, Long> {

    Optional<IndicatorLatest> findByIndicatorCode(String indicatorCode);

    List<IndicatorLatest> findByIndicatorCodeIn(Collection<String> indicatorCodes);
}
