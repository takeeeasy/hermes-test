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
public class BeaCollector implements DataCollector {

    private static final Logger log = LoggerFactory.getLogger(BeaCollector.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public BeaCollector(RestClient.Builder restClientBuilder,
                        @Value("${bea.api-key}") String apiKey,
                        @Value("${bea.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.build();
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    @Override
    public String getSourceCode() {
        return "BEA";
    }

    @Override
    public List<String> getDefaultSeries() {
        return List.of("NIPA:T10105", "NIPA:T20804", "NIPA:T20806");
    }

    @Override
    public List<EconomicIndicator> collect(String seriesId, LocalDate startDate, LocalDate endDate) {
        try {
            String[] parts = seriesId.split(":");
            if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
                log.warn("Invalid BEA seriesId format: {} (expected DATASET:TABLE)", seriesId);
                return List.of();
            }
            String dataset = parts[0];
            String table = parts[1];

            BeaResponse response = restClient.get()
                .uri(baseUrl, uriBuilder -> uriBuilder
                    .queryParam("UserID", apiKey)
                    .queryParam("Method", "GetData")
                    .queryParam("DatasetName", dataset)
                    .queryParam("TableName", table)
                    .queryParam("Year", yearRange(startDate, endDate))
                    .queryParam("ResultFormat", "json")
                    .build())
                .retrieve()
                .body(BeaResponse.class);

            if (response == null || response.BEAAPI() == null
                || response.BEAAPI().Results() == null
                || response.BEAAPI().Results().Data() == null) {
                return List.of();
            }

            List<EconomicIndicator> indicators = new ArrayList<>();
            for (BeaData dataPoint : response.BEAAPI().Results().Data()) {
                if (dataPoint.DataValue() == null
                    || dataPoint.DataValue().isBlank()
                    || ".".equals(dataPoint.DataValue())) {
                    continue;
                }
                LocalDate observationDate = parseTimePeriod(dataPoint.TimePeriod());
                if (observationDate == null) {
                    continue;
                }
                EconomicIndicator indicator = new EconomicIndicator();
                indicator.setSeriesId(seriesId);
                indicator.setValue(new BigDecimal(dataPoint.DataValue().replace(",", "").trim()));
                indicator.setObservationDate(observationDate);
                indicator.setFrequency(frequencyFor(dataPoint.TimePeriod()));
                indicator.setUnits("USD");
                indicator.setSeasonallyAdjusted(false);
                indicator.setSource("BEA");
                indicator.setCollectedAt(LocalDateTime.now());
                indicator.setRawPayload(toJson(dataPoint));
                indicators.add(indicator);
            }
            return indicators;
        } catch (Exception e) {
            log.error("Failed to collect BEA data for series {}", seriesId, e);
            return List.of();
        }
    }

    private String yearRange(LocalDate startDate, LocalDate endDate) {
        int startYear = startDate.getYear();
        int endYear = endDate.getYear();
        if (startYear == endYear) {
            return String.valueOf(startYear);
        }
        List<String> years = new ArrayList<>();
        for (int year = startYear; year <= endYear; year++) {
            years.add(String.valueOf(year));
        }
        return String.join(",", years);
    }

    private LocalDate parseTimePeriod(String timePeriod) {
        if (timePeriod == null || timePeriod.isBlank()) {
            return null;
        }
        String tp = timePeriod.trim();
        try {
            if (tp.matches("\\d{4}Q[1-4]")) {
                int year = Integer.parseInt(tp.substring(0, 4));
                int quarter = Integer.parseInt(tp.substring(5));
                int month = (quarter - 1) * 3 + 1;
                return LocalDate.of(year, month, 1);
            }
            if (tp.matches("\\d{4}M\\d{2}")) {
                int year = Integer.parseInt(tp.substring(0, 4));
                int month = Integer.parseInt(tp.substring(5, 7));
                return LocalDate.of(year, month, 1);
            }
            if (tp.matches("\\d{4}")) {
                return LocalDate.of(Integer.parseInt(tp), 1, 1);
            }
        } catch (NumberFormatException e) {
            log.warn("Unparseable BEA time period: {}", timePeriod);
            return null;
        }
        log.warn("Unparseable BEA time period: {}", timePeriod);
        return null;
    }

    private String frequencyFor(String timePeriod) {
        if (timePeriod != null && timePeriod.contains("Q")) {
            return "QUARTERLY";
        }
        if (timePeriod != null && timePeriod.contains("M")) {
            return "MONTHLY";
        }
        return "YEARLY";
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize BEA data point", e);
            return null;
        }
    }

    record BeaResponse(BeaApi BEAAPI) {
    }

    record BeaApi(ResultsWrapper Results) {
    }

    record ResultsWrapper(List<BeaData> Data) {
    }

    record BeaData(String TableName, String LineNumber, String SeriesCode, String DataValue,
                   String TimePeriod, String NoteRef) {
    }
}
