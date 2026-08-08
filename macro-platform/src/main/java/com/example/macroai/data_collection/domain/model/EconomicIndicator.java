package com.example.macroai.data_collection.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "dc_economic_indicators", uniqueConstraints = {
    @UniqueConstraint(name = "uk_dc_economic_indicators_series_date",
        columnNames = {"series_id", "observation_date"})
})
public class EconomicIndicator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "series_id", nullable = false, length = 50)
    private String seriesId;

    @Column(length = 500)
    private String title;

    @Column(nullable = false, precision = 20, scale = 6)
    private BigDecimal value;

    @Column(name = "observation_date", nullable = false)
    private LocalDate observationDate;

    @Column(length = 20)
    private String frequency;

    @Column(length = 50)
    private String units;

    @Column(name = "seasonally_adjusted", nullable = false)
    private boolean seasonallyAdjusted;

    @Column(nullable = false, length = 20)
    private String source = "FRED";

    @Column(name = "collected_at", nullable = false)
    private LocalDateTime collectedAt;

    @Column(name = "raw_payload", columnDefinition = "jsonb")
    private String rawPayload;

    public EconomicIndicator() {
    }

    public EconomicIndicator(Long id, String seriesId, String title, BigDecimal value,
                             LocalDate observationDate, String frequency, String units,
                             boolean seasonallyAdjusted, String source, LocalDateTime collectedAt) {
        this.id = id;
        this.seriesId = seriesId;
        this.title = title;
        this.value = value;
        this.observationDate = observationDate;
        this.frequency = frequency;
        this.units = units;
        this.seasonallyAdjusted = seasonallyAdjusted;
        this.source = source;
        this.collectedAt = collectedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSeriesId() {
        return seriesId;
    }

    public void setSeriesId(String seriesId) {
        this.seriesId = seriesId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getValue() {
        return value;
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public LocalDate getObservationDate() {
        return observationDate;
    }

    public void setObservationDate(LocalDate observationDate) {
        this.observationDate = observationDate;
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        this.frequency = frequency;
    }

    public String getUnits() {
        return units;
    }

    public void setUnits(String units) {
        this.units = units;
    }

    public boolean isSeasonallyAdjusted() {
        return seasonallyAdjusted;
    }

    public void setSeasonallyAdjusted(boolean seasonallyAdjusted) {
        this.seasonallyAdjusted = seasonallyAdjusted;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(LocalDateTime collectedAt) {
        this.collectedAt = collectedAt;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }
}
