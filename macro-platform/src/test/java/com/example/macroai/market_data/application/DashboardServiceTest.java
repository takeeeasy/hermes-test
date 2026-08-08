package com.example.macroai.market_data.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.macroai.common.InvalidParameterException;
import com.example.macroai.common.ResourceNotFoundException;
import com.example.macroai.market_data.domain.model.IndicatorLatest;
import com.example.macroai.market_data.domain.model.IndicatorMaster;
import com.example.macroai.market_data.domain.model.IndicatorSeries;
import com.example.macroai.market_data.domain.repository.IndicatorLatestRepository;
import com.example.macroai.market_data.domain.repository.IndicatorMasterRepository;
import com.example.macroai.market_data.domain.repository.IndicatorSeriesRepository;
import com.example.macroai.market_data.web.dto.IndicatorSeriesResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private IndicatorMasterRepository masterRepository;

    @Mock
    private IndicatorSeriesRepository seriesRepository;

    @Mock
    private IndicatorLatestRepository latestRepository;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getIndicatorsBuildsItemsWithLatestAndPageMeta() {
        IndicatorMaster master = master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1);
        IndicatorLatest latest = latest("DXY", "104.09");
        when(masterRepository.search(any(), any(), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(master), PageRequest.of(0, 20), 1));
        when(latestRepository.findByIndicatorCodeIn(anyList())).thenReturn(List.of(latest));

        PagedResult<?> result = dashboardService.getIndicators(null, null, 1, 20);

        assertThat(result.data()).isNotNull();
        assertThat(result.meta().page()).isEqualTo(1);
        assertThat(result.meta().totalCount()).isEqualTo(1);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(masterRepository).search(any(), any(), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    void getIndicatorsRejectsInvalidPaging() {
        assertThatThrownBy(() -> dashboardService.getIndicators(null, null, 0, 20))
            .isInstanceOf(InvalidParameterException.class)
            .hasFieldOrPropertyWithValue("code", "INVALID_PARAMETER");

        assertThatThrownBy(() -> dashboardService.getIndicators(null, null, 1, 101))
            .isInstanceOf(InvalidParameterException.class)
            .hasFieldOrPropertyWithValue("code", "INVALID_PARAMETER");
    }

    @Test
    void getIndicatorDetailReturnsMetadataAndLatest() {
        IndicatorMaster master = master("SPREAD_10Y_2Y", "미국 10Y-2Y 금리차", "RATE_MONEY", "PERCENT", "FRED", true, 1);
        IndicatorLatest latest = latest("SPREAD_10Y_2Y", "0.19");
        when(masterRepository.findByCode("SPREAD_10Y_2Y")).thenReturn(Optional.of(master));
        when(latestRepository.findByIndicatorCode("SPREAD_10Y_2Y")).thenReturn(Optional.of(latest));

        var detail = dashboardService.getIndicatorDetail("SPREAD_10Y_2Y");

        assertThat(detail.code()).isEqualTo("SPREAD_10Y_2Y");
        assertThat(detail.isDerived()).isTrue();
        assertThat(detail.latest().value()).isEqualByComparingTo("0.19");
    }

    @Test
    void getIndicatorDetailThrowsWhenIndicatorMissing() {
        when(masterRepository.findByCode(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dashboardService.getIndicatorDetail("NOPE"))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasFieldOrPropertyWithValue("code", "RESOURCE_NOT_FOUND");
    }

    @Test
    void getSeriesAnchorsRangeOnLatestObservation() {
        IndicatorMaster master = master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1);
        IndicatorLatest latest = latest("DXY", "104.09");
        latest.setLatestObservedAt(ts(2026, 8, 1));
        when(masterRepository.findByCode("DXY")).thenReturn(Optional.of(master));
        when(latestRepository.findByIndicatorCode("DXY")).thenReturn(Optional.of(latest));
        when(seriesRepository.findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
            anyString(), any(), any())).thenReturn(List.of(series("DXY", 2026, 8, 1, "104.09")));

        IndicatorSeriesResponse response = dashboardService.getIndicatorSeries("DXY", "1M", null, null, "daily");

        assertThat(response.range()).isEqualTo("1M");
        assertThat(response.points()).hasSize(1);

        ArgumentCaptor<OffsetDateTime> startCaptor = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> endCaptor = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(seriesRepository).findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
            eq("DXY"), startCaptor.capture(), endCaptor.capture());
        assertThat(startCaptor.getValue()).isEqualTo(ts(2026, 7, 1));
        assertThat(endCaptor.getValue()).isEqualTo(ts(2026, 8, 1));
    }

    @Test
    void getSeriesFromToTakesPriorityOverRange() {
        IndicatorMaster master = master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1);
        when(masterRepository.findByCode("DXY")).thenReturn(Optional.of(master));
        when(seriesRepository.findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
            anyString(), any(), any())).thenReturn(List.of());

        IndicatorSeriesResponse response = dashboardService.getIndicatorSeries(
            "DXY", "1M", "2026-01-01", "2026-04-01", "daily");

        assertThat(response.range()).isEqualTo("CUSTOM");
        ArgumentCaptor<OffsetDateTime> startCaptor = ArgumentCaptor.forClass(OffsetDateTime.class);
        ArgumentCaptor<OffsetDateTime> endCaptor = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(seriesRepository).findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
            eq("DXY"), startCaptor.capture(), endCaptor.capture());
        assertThat(startCaptor.getValue()).isEqualTo(ts(2026, 1, 1));
        assertThat(endCaptor.getValue()).isEqualTo(ts(2026, 4, 1));
    }

    @Test
    void getSeriesRejectsInvalidRange() {
        when(masterRepository.findByCode(anyString())).thenReturn(Optional.of(master("DXY", "Dollar Index",
            "FX_COMMODITY", "INDEX", "MARKET", false, 1)));

        assertThatThrownBy(() -> dashboardService.getIndicatorSeries("DXY", "9M", null, null, "daily"))
            .isInstanceOf(InvalidParameterException.class)
            .hasFieldOrPropertyWithValue("code", "INVALID_PARAMETER");
    }

    @Test
    void getSeriesAggregatesPointsByMonth() {
        IndicatorMaster master = master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1);
        when(masterRepository.findByCode("DXY")).thenReturn(Optional.of(master));
        when(seriesRepository.findByIndicatorCodeAndObservedAtBetweenOrderByObservedAtAsc(
            anyString(), any(), any())).thenReturn(List.of(
            series("DXY", 2026, 7, 1, "103.8"),
            series("DXY", 2026, 8, 1, "103.9"),
            series("DXY", 2026, 8, 15, "104.09")));

        IndicatorSeriesResponse response = dashboardService.getIndicatorSeries(
            "DXY", "1Y", "2026-07-01", "2026-08-15", "monthly");

        assertThat(response.points()).hasSize(2);
        assertThat(response.points().get(0).observedAt()).isEqualTo(ts(2026, 7, 1));
        assertThat(response.points().get(1).observedAt()).isEqualTo(ts(2026, 8, 15));
    }

    @Test
    void getLatestIndicatorsSkipsMastersWithoutCache() {
        IndicatorMaster withLatest = master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1);
        IndicatorMaster withoutLatest = master("NOPE", "No Cache", "MACRO", "PERCENT", "FRED", false, 1);
        when(masterRepository.findByActiveTrueOrderByGroupCodeAscDisplayOrderAscCodeAsc())
            .thenReturn(List.of(withLatest, withoutLatest));
        when(latestRepository.findByIndicatorCodeIn(anyList()))
            .thenReturn(List.of(latest("DXY", "104.09")));

        var result = dashboardService.getLatestIndicators();

        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).code()).isEqualTo("DXY");
    }

    @Test
    void getOverviewOrdersGroupsAndAttachesLatest() {
        when(masterRepository.findByActiveTrueOrderByGroupCodeAscDisplayOrderAscCodeAsc())
            .thenReturn(List.of(
                master("SPREAD_10Y_2Y", "미국 10Y-2Y 금리차", "RATE_MONEY", "PERCENT", "FRED", true, 1),
                master("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", false, 1),
                master("CPI", "미국 소비자물가지수 (전년동월비)", "MACRO", "PCT_CHG", "FRED", false, 1)));
        when(latestRepository.findByIndicatorCodeIn(anyList()))
            .thenReturn(List.of(
                latest("SPREAD_10Y_2Y", "0.19"),
                latest("DXY", "104.09"),
                latest("CPI", "3.0")));

        var result = dashboardService.getDashboardOverview();

        assertThat(result.groups()).extracting("groupCode")
            .containsExactly("RATE_MONEY", "FX_COMMODITY", "MACRO");
        assertThat(result.groups().get(0).groupName()).isEqualTo("금리/통화");
        assertThat(result.groups().get(0).indicators().get(0).code()).isEqualTo("SPREAD_10Y_2Y");
        assertThat(result.groups().get(1).indicators().get(0).latestValue()).isEqualByComparingTo("104.09");
    }

    private IndicatorMaster master(String code, String name, String groupCode, String unit,
                                   String sourceCode, boolean derived, int displayOrder) {
        IndicatorMaster master = new IndicatorMaster();
        master.setCode(code);
        master.setName(name);
        master.setGroupCode(groupCode);
        master.setUnit(unit);
        master.setSourceCode(sourceCode);
        master.setDerived(derived);
        master.setDisplayOrder(displayOrder);
        master.setActive(true);
        return master;
    }

    private IndicatorSeries series(String code, int year, int month, int day, String value) {
        IndicatorSeries series = new IndicatorSeries();
        series.setIndicatorCode(code);
        series.setObservedAt(ts(year, month, day));
        series.setValue(new BigDecimal(value));
        return series;
    }

    private IndicatorLatest latest(String code, String value) {
        IndicatorLatest latest = new IndicatorLatest();
        latest.setIndicatorCode(code);
        latest.setLatestValue(new BigDecimal(value));
        latest.setLatestObservedAt(ts(2026, 8, 1));
        return latest;
    }

    private OffsetDateTime ts(int year, int month, int day) {
        return LocalDate.of(year, month, day).atStartOfDay().atOffset(ZoneOffset.UTC);
    }
}
