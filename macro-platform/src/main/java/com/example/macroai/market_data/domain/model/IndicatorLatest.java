package com.example.macroai.market_data.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "mkt_indicator_latest")
public class IndicatorLatest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "indicator_code", nullable = false, unique = true, length = 64)
    private String indicatorCode;

    @Column(name = "latest_value", nullable = false, precision = 18, scale = 6)
    private BigDecimal latestValue;

    @Column(name = "latest_observed_at", nullable = false)
    private OffsetDateTime latestObservedAt;

    @Column(name = "prev_value", precision = 18, scale = 6)
    private BigDecimal prevValue;

    @Column(name = "change", precision = 18, scale = 6)
    private BigDecimal change;

    @Column(name = "change_pct", precision = 18, scale = 6)
    private BigDecimal changePct;

    @Column(name = "change_1m", precision = 18, scale = 6)
    private BigDecimal change1m;

    @Column(name = "change_3m", precision = 18, scale = 6)
    private BigDecimal change3m;

    @Column(name = "change_6m", precision = 18, scale = 6)
    private BigDecimal change6m;

    @Column(name = "change_1y", precision = 18, scale = 6)
    private BigDecimal change1y;

    @Column(name = "change_5y", precision = 18, scale = 6)
    private BigDecimal change5y;

    @Column(name = "snapshot_at", nullable = false)
    private OffsetDateTime snapshotAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public IndicatorLatest() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIndicatorCode() {
        return indicatorCode;
    }

    public void setIndicatorCode(String indicatorCode) {
        this.indicatorCode = indicatorCode;
    }

    public BigDecimal getLatestValue() {
        return latestValue;
    }

    public void setLatestValue(BigDecimal latestValue) {
        this.latestValue = latestValue;
    }

    public OffsetDateTime getLatestObservedAt() {
        return latestObservedAt;
    }

    public void setLatestObservedAt(OffsetDateTime latestObservedAt) {
        this.latestObservedAt = latestObservedAt;
    }

    public BigDecimal getPrevValue() {
        return prevValue;
    }

    public void setPrevValue(BigDecimal prevValue) {
        this.prevValue = prevValue;
    }

    public BigDecimal getChange() {
        return change;
    }

    public void setChange(BigDecimal change) {
        this.change = change;
    }

    public BigDecimal getChangePct() {
        return changePct;
    }

    public void setChangePct(BigDecimal changePct) {
        this.changePct = changePct;
    }

    public BigDecimal getChange1m() {
        return change1m;
    }

    public void setChange1m(BigDecimal change1m) {
        this.change1m = change1m;
    }

    public BigDecimal getChange3m() {
        return change3m;
    }

    public void setChange3m(BigDecimal change3m) {
        this.change3m = change3m;
    }

    public BigDecimal getChange6m() {
        return change6m;
    }

    public void setChange6m(BigDecimal change6m) {
        this.change6m = change6m;
    }

    public BigDecimal getChange1y() {
        return change1y;
    }

    public void setChange1y(BigDecimal change1y) {
        this.change1y = change1y;
    }

    public BigDecimal getChange5y() {
        return change5y;
    }

    public void setChange5y(BigDecimal change5y) {
        this.change5y = change5y;
    }

    public OffsetDateTime getSnapshotAt() {
        return snapshotAt;
    }

    public void setSnapshotAt(OffsetDateTime snapshotAt) {
        this.snapshotAt = snapshotAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
