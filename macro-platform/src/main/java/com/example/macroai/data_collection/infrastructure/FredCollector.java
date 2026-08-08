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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class FredCollector implements DataCollector {

    private static final Logger log = LoggerFactory.getLogger(FredCollector.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public FredCollector(RestClient.Builder restClientBuilder,
                         @Value("${fred.api-key}") String apiKey,
                         @Value("${fred.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    @Override
    public String getSourceCode() {
        return "FRED";
    }

    @Override
    public List<String> getDefaultSeries() {
        return List.of("DGS10", "DGS2", "M2SL", "FEDFUNDS", "CPIAUCSL", "PCEPI");
    }

    @Override
    public List<EconomicIndicator> collect(String seriesId, LocalDate startDate, LocalDate endDate) {
        try {
            FredResponse response = restClient.get()
                .uri(baseUrl + "/series/observations", uriBuilder -> uriBuilder
                    .queryParam("series_id", seriesId)
                    .queryParam("api_key", apiKey)
                    .queryParam("file_type", "json")
                    .queryParam("observation_start", startDate)
                    .queryParam("observation_end", endDate)
                    .build())
                .retrieve()
                .body(FredResponse.class);

            if (response == null || response.observations() == null) {
                return List.of();
            }

            List<EconomicIndicator> indicators = new ArrayList<>();
            for (FredObservation observation : response.observations()) {
                if (observation.value() == null
                    || observation.value().isBlank()
                    || ".".equals(observation.value())) {
                    continue;
                }
                EconomicIndicator indicator = new EconomicIndicator();
                indicator.setSeriesId(seriesId);
                indicator.setValue(new BigDecimal(observation.value()));
                indicator.setObservationDate(LocalDate.parse(observation.date()));
                indicator.setUnits(response.units());
                indicator.setSeasonallyAdjusted(false);
                indicator.setSource("FRED");
                indicator.setCollectedAt(LocalDateTime.now());
                indicator.setRawPayload(toJson(observation));
                indicators.add(indicator);
            }
            return indicators;
        } catch (Exception e) {
            log.error("Failed to collect FRED data for series {}", seriesId, e);
            return List.of();
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize FRED observation", e);
            return null;
        }
    }

    record FredResponse(String units, List<FredObservation> observations) {
    }

    record FredObservation(String date, String value) {
    }
}
