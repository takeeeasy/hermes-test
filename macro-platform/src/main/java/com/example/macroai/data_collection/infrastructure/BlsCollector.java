package com.example.macroai.data_collection.infrastructure;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import com.example.macroai.data_collection.domain.service.DataCollector;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BlsCollector implements DataCollector {

    private static final Logger log = LoggerFactory.getLogger(BlsCollector.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public BlsCollector(RestClient.Builder restClientBuilder,
                        @Value("${bls.api-key}") String apiKey,
                        @Value("${bls.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    @Override
    public String getSourceCode() {
        return "BLS";
    }

    @Override
    public List<String> getDefaultSeries() {
        return List.of("CUUR0000SA0", "SUUR0000SA0", "LNS14000000", "CES0000000001");
    }

    @Override
    public List<EconomicIndicator> collect(String seriesId, LocalDate startDate, LocalDate endDate) {
        try {
            Map<String, Object> requestBody = Map.of(
                "seriesid", List.of(seriesId),
                "startyear", String.valueOf(startDate.getYear()),
                "endyear", String.valueOf(endDate.getYear()));

            BlsResponse response = restClient.post()
                .uri(baseUrl + "/timedataapi/v1/timeseries")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(requestBody)
                .retrieve()
                .body(BlsResponse.class);

            if (response == null || response.results() == null || response.results().series() == null) {
                return List.of();
            }

            Series series = response.results().series().stream()
                .filter(s -> seriesId.equals(s.seriesID()))
                .findFirst()
                .orElse(null);
            if (series == null || series.data() == null) {
                return List.of();
            }

            List<EconomicIndicator> indicators = new ArrayList<>();
            for (DataPoint dataPoint : series.data()) {
                if (dataPoint.value() == null
                    || dataPoint.value().isBlank()
                    || ".".equals(dataPoint.value())) {
                    continue;
                }
                LocalDate observationDate = parsePeriod(dataPoint.year(), dataPoint.period());
                if (observationDate == null) {
                    continue;
                }
                EconomicIndicator indicator = new EconomicIndicator();
                indicator.setSeriesId(seriesId);
                indicator.setValue(new BigDecimal(dataPoint.value()));
                indicator.setObservationDate(observationDate);
                indicator.setFrequency("MONTHLY");
                indicator.setUnits(unitsFor(seriesId));
                indicator.setSeasonallyAdjusted(false);
                indicator.setSource("BLS");
                indicator.setCollectedAt(LocalDateTime.now());
                indicator.setRawPayload(toJson(dataPoint));
                indicators.add(indicator);
            }
            return indicators;
        } catch (Exception e) {
            log.error("Failed to collect BLS data for series {}", seriesId, e);
            return List.of();
        }
    }

    private String unitsFor(String seriesId) {
        if ("CUUR0000SA0".equals(seriesId) || "SUUR0000SA0".equals(seriesId)) {
            return "INDEX";
        }
        if ("LNS14000000".equals(seriesId)) {
            return "PERCENT";
        }
        if ("CES0000000001".equals(seriesId)) {
            return "THOUSANDS";
        }
        return "INDEX";
    }

    private LocalDate parsePeriod(String year, String period) {
        if (year == null || period == null || !period.startsWith("M")) {
            return null;
        }
        try {
            int yearValue = Integer.parseInt(year.trim());
            int month = Integer.parseInt(period.substring(1));
            if (month < 1 || month > 12) {
                return null;
            }
            return LocalDate.of(yearValue, month, 1);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize BLS data point", e);
            return null;
        }
    }

    record BlsResponse(@JsonProperty("Results") Results results) {
    }

    record Results(List<Series> series) {
    }

    record Series(String seriesID, List<DataPoint> data) {
    }

    record DataPoint(String year, String period, String value, String latest) {
    }
}
