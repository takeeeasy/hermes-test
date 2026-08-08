package com.example.macroai.data_collection.infrastructure;

import com.example.macroai.data_collection.domain.model.EconomicIndicator;
import com.example.macroai.data_collection.domain.service.DataCollector;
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
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class TreasuryCollector implements DataCollector {

    private static final Logger log = LoggerFactory.getLogger(TreasuryCollector.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<String, String> ENDPOINTS = Map.of(
        "TGA", "slgts",
        "DEBT", "debt_to_penny",
        "RATES", "avg_interest_rates");

    private final RestClient restClient;
    private final String baseUrl;

    public TreasuryCollector(RestClient.Builder restClientBuilder,
                             @Value("${treasury.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.build();
        this.baseUrl = baseUrl;
    }

    @Override
    public String getSourceCode() {
        return "TREASURY";
    }

    @Override
    public List<String> getDefaultSeries() {
        return List.of("TGA", "DEBT", "RATES");
    }

    @Override
    public List<EconomicIndicator> collect(String seriesId, LocalDate startDate, LocalDate endDate) {
        try {
            String endpoint = ENDPOINTS.get(seriesId);
            if (endpoint == null) {
                log.warn("Unknown TREASURY seriesId: {}", seriesId);
                return List.of();
            }

            TreasuryResponse response = restClient.get()
                .uri(baseUrl + "/v2/accounting/od/" + endpoint, uriBuilder -> uriBuilder
                    .queryParam("fields", fieldsFor(seriesId))
                    .queryParam("filter", "record_date:gte:" + startDate + ",record_date:lte:" + endDate)
                    .queryParam("page[size]", "10000")
                    .queryParam("sort", "-record_date")
                    .build())
                .retrieve()
                .body(TreasuryResponse.class);

            if (response == null || response.data() == null) {
                return List.of();
            }

            List<EconomicIndicator> indicators = new ArrayList<>();
            for (TreasuryData dataPoint : response.data()) {
                if (dataPoint.record_date() == null || dataPoint.record_date().isBlank()) {
                    continue;
                }
                String rawValue = valueFor(seriesId, dataPoint);
                if (rawValue == null
                    || rawValue.isBlank()
                    || ".".equals(rawValue)) {
                    continue;
                }
                EconomicIndicator indicator = new EconomicIndicator();
                indicator.setSeriesId(seriesId);
                indicator.setValue(new BigDecimal(rawValue));
                indicator.setObservationDate(LocalDate.parse(dataPoint.record_date()));
                indicator.setFrequency("DAILY");
                indicator.setUnits("RATES".equals(seriesId) ? "PERCENT" : "USD");
                indicator.setSeasonallyAdjusted(false);
                indicator.setSource("TREASURY");
                indicator.setCollectedAt(LocalDateTime.now());
                indicator.setRawPayload(toJson(dataPoint));
                indicators.add(indicator);
            }
            return indicators;
        } catch (Exception e) {
            log.error("Failed to collect TREASURY data for series {}", seriesId, e);
            return List.of();
        }
    }

    private String fieldsFor(String seriesId) {
        return switch (seriesId) {
            case "TGA" -> "record_date,close_today_bal";
            case "DEBT" -> "record_date,debt_held_by_amt";
            case "RATES" -> "record_date,security_desc,avg_interest_rate_amt";
            default -> "record_date";
        };
    }

    private String valueFor(String seriesId, TreasuryData dataPoint) {
        return switch (seriesId) {
            case "TGA" -> dataPoint.close_today_bal();
            case "DEBT" -> dataPoint.debt_held_by_amt();
            case "RATES" -> dataPoint.avg_interest_rate_amt();
            default -> null;
        };
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize TREASURY data point", e);
            return null;
        }
    }

    record TreasuryResponse(List<TreasuryData> data) {
    }

    record TreasuryData(String record_date, String security_desc, String avg_interest_rate_amt,
                        String debt_held_by_amt, String close_today_bal) {
    }
}
