package com.example.macroai.market_data.web;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.macroai.market_data.domain.model.IndicatorLatest;
import com.example.macroai.market_data.domain.model.IndicatorMaster;
import com.example.macroai.market_data.domain.model.IndicatorSeries;
import com.example.macroai.market_data.domain.repository.IndicatorLatestRepository;
import com.example.macroai.market_data.domain.repository.IndicatorMasterRepository;
import com.example.macroai.market_data.domain.repository.IndicatorSeriesRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IndicatorMasterRepository masterRepository;

    @Autowired
    private IndicatorSeriesRepository seriesRepository;

    @Autowired
    private IndicatorLatestRepository latestRepository;

    @BeforeEach
    void setUp() {
        latestRepository.deleteAll();
        seriesRepository.deleteAll();
        masterRepository.deleteAll();
        seedAll();
    }

    @Test
    void listIndicatorsReturnsPagedItemsWithLatestValues() throws Exception {
        mockMvc.perform(get("/api/v1/indicators"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.error").value(nullValue()))
            .andExpect(jsonPath("$.data.items", hasSize(5)))
            .andExpect(jsonPath("$.data.items[0].code").value("DXY"))
            .andExpect(jsonPath("$.data.items[0].latest.value").value(104.09))
            .andExpect(jsonPath("$.data.items[0].latest.changePct").value(-0.39))
            .andExpect(jsonPath("$.data.items[4].code").value("SPREAD_10Y_2Y"))
            .andExpect(jsonPath("$.data.items[4].isDerived").value(true))
            .andExpect(jsonPath("$.data.items[4].latest.value").value(0.19))
            .andExpect(jsonPath("$.meta.totalCount").value(5))
            .andExpect(jsonPath("$.meta.page").value(1))
            .andExpect(jsonPath("$.meta.hasNext").value(false));
    }

    @Test
    void listIndicatorsFiltersByGroup() throws Exception {
        mockMvc.perform(get("/api/v1/indicators").param("group", "FX_COMMODITY"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(3)))
            .andExpect(jsonPath("$.meta.totalCount").value(3))
            .andExpect(jsonPath("$.data.items[0].groupCode").value("FX_COMMODITY"))
            .andExpect(jsonPath("$.data.items[2].code").value("GOLD"));
    }

    @Test
    void listIndicatorsSearchesByKeyword() throws Exception {
        mockMvc.perform(get("/api/v1/indicators").param("keyword", "dxy"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].code").value("DXY"));

        mockMvc.perform(get("/api/v1/indicators").param("keyword", "유가"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.data.items[0].code").value("WTI"));
    }

    @Test
    void listIndicatorsSupportsPagination() throws Exception {
        mockMvc.perform(get("/api/v1/indicators").param("page", "2").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(2)))
            .andExpect(jsonPath("$.meta.page").value(2))
            .andExpect(jsonPath("$.meta.size").value(2))
            .andExpect(jsonPath("$.meta.totalCount").value(5))
            .andExpect(jsonPath("$.meta.totalPages").value(3))
            .andExpect(jsonPath("$.meta.hasNext").value(true));

        mockMvc.perform(get("/api/v1/indicators").param("page", "3").param("size", "2"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(1)))
            .andExpect(jsonPath("$.meta.hasNext").value(false));
    }

    @Test
    void listIndicatorsRejectsInvalidPaging() throws Exception {
        mockMvc.perform(get("/api/v1/indicators").param("size", "0"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("INVALID_PARAMETER"));

        mockMvc.perform(get("/api/v1/indicators").param("size", "abc"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_PARAMETER"));
    }

    @Test
    void getIndicatorDetailReturnsMetadataAndLatest() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/SPREAD_10Y_2Y"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.code").value("SPREAD_10Y_2Y"))
            .andExpect(jsonPath("$.data.name").value("미국 10Y-2Y 금리차"))
            .andExpect(jsonPath("$.data.groupCode").value("RATE_MONEY"))
            .andExpect(jsonPath("$.data.unit").value("PERCENT"))
            .andExpect(jsonPath("$.data.sourceCode").value("FRED"))
            .andExpect(jsonPath("$.data.seriesRef").value("DGS10-DGS2"))
            .andExpect(jsonPath("$.data.isDerived").value(true))
            .andExpect(jsonPath("$.data.latest.value").value(0.19))
            .andExpect(jsonPath("$.data.latest.prevValue").value(0.15))
            .andExpect(jsonPath("$.data.latest.change").value(0.04))
            .andExpect(jsonPath("$.data.latest.changePct").value(26.67))
            .andExpect(jsonPath("$.data.latest.change1m").value(26.67))
            .andExpect(jsonPath("$.data.latest.change1y").value(-57.78))
            .andExpect(jsonPath("$.data.latest.observedAt").value(matchesPattern("^2026-08-01.*")));
    }

    @Test
    void getIndicatorDetailReturns404ForUnknownCode() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/UNKNOWN"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.data").value(nullValue()))
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"))
            .andExpect(jsonPath("$.error.message").value("지표를 찾을 수 없습니다."))
            .andExpect(jsonPath("$.error.details[0].field").value("code"));
    }

    @Test
    void getSeriesReturnsPointsForDefaultRange() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/DXY/series"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.code").value("DXY"))
            .andExpect(jsonPath("$.data.name").value("Dollar Index"))
            .andExpect(jsonPath("$.data.unit").value("INDEX"))
            .andExpect(jsonPath("$.data.range").value("1Y"))
            .andExpect(jsonPath("$.data.points", hasSize(13)))
            .andExpect(jsonPath("$.data.points[0].value").value(101.5))
            .andExpect(jsonPath("$.data.points[0].observedAt").value(matchesPattern("^2025-08-01.*")))
            .andExpect(jsonPath("$.data.points[12].value").value(104.09));
    }

    @Test
    void getSeriesRespectsRangeFilter() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/DXY/series").param("range", "1M"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.range").value("1M"))
            .andExpect(jsonPath("$.data.points", hasSize(2)))
            .andExpect(jsonPath("$.data.points[1].value").value(104.09));

        mockMvc.perform(get("/api/v1/indicators/DXY/series").param("range", "3M"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.range").value("3M"))
            .andExpect(jsonPath("$.data.points", hasSize(4)));
    }

    @Test
    void getSeriesFromToOverridesRange() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/DXY/series")
                .param("range", "5Y")
                .param("from", "2026-01-01")
                .param("to", "2026-04-01"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.range").value("CUSTOM"))
            .andExpect(jsonPath("$.data.points", hasSize(4)))
            .andExpect(jsonPath("$.data.points[0].value").value(103.8))
            .andExpect(jsonPath("$.data.points[3].value").value(102.5));
    }

    @Test
    void getSeriesRejectsInvalidRange() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/DXY/series").param("range", "9M"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error.code").value("INVALID_PARAMETER"))
            .andExpect(jsonPath("$.error.details[0].field").value("range"));
    }

    @Test
    void getSeriesReturns404ForUnknownIndicator() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/UNKNOWN/series"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void getLatestReturnsAllIndicatorSummaries() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/latest"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.generatedAt").exists())
            .andExpect(jsonPath("$.data.items", hasSize(5)))
            .andExpect(jsonPath("$.data.items[0].code").value("DXY"))
            .andExpect(jsonPath("$.data.items[0].latestValue").value(104.09))
            .andExpect(jsonPath("$.data.items[4].code").value("SPREAD_10Y_2Y"))
            .andExpect(jsonPath("$.data.items[4].change1y").value(-57.78))
            .andExpect(jsonPath("$.data.items[4].change5y").value(nullValue()));
    }

    @Test
    void getOverviewReturnsGroupedIndicators() throws Exception {
        mockMvc.perform(get("/api/v1/dashboard/overview"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.generatedAt").exists())
            .andExpect(jsonPath("$.data.groups", hasSize(3)))
            .andExpect(jsonPath("$.data.groups[0].groupCode").value("RATE_MONEY"))
            .andExpect(jsonPath("$.data.groups[0].groupName").value("금리/통화"))
            .andExpect(jsonPath("$.data.groups[0].indicators", hasSize(1)))
            .andExpect(jsonPath("$.data.groups[0].indicators[0].code").value("SPREAD_10Y_2Y"))
            .andExpect(jsonPath("$.data.groups[0].indicators[0].latestValue").value(0.19))
            .andExpect(jsonPath("$.data.groups[1].groupCode").value("FX_COMMODITY"))
            .andExpect(jsonPath("$.data.groups[1].groupName").value("환율/원자재"))
            .andExpect(jsonPath("$.data.groups[1].indicators", hasSize(3)))
            .andExpect(jsonPath("$.data.groups[1].indicators[0].code").value("DXY"))
            .andExpect(jsonPath("$.data.groups[2].groupCode").value("MACRO"))
            .andExpect(jsonPath("$.data.groups[2].indicators", hasSize(1)))
            .andExpect(jsonPath("$.data.groups[2].indicators[0].code").value("CPI"))
            .andExpect(jsonPath("$.data.groups[2].indicators[0].changePct").value(-3.23));
    }

    @Test
    void latestRouteTakesPrecedenceOverPathVariable() throws Exception {
        mockMvc.perform(get("/api/v1/indicators/latest"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.items", hasSize(5)));

        mockMvc.perform(get("/api/v1/indicators/latest/series"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    private void seedAll() {
        indicator("SPREAD_10Y_2Y", "미국 10Y-2Y 금리차", "RATE_MONEY", "PERCENT", "FRED", "DGS10-DGS2", true,
            "미국 10년물과 2년물 국채금리 차이", 1);
        indicator("DXY", "Dollar Index", "FX_COMMODITY", "INDEX", "MARKET", "DXY", false,
            "미국 달러화 가치 지수", 1);
        indicator("WTI", "WTI 유가", "FX_COMMODITY", "USD", "MARKET", "WTI", false,
            "미국 서부텍사스중질유 현물 가격", 2);
        indicator("GOLD", "금", "FX_COMMODITY", "USD", "MARKET", "GOLD", false,
            "국제 금 가격 (런던 금 고정)", 3);
        indicator("CPI", "미국 소비자물가지수 (전년동월비)", "MACRO", "PCT_CHG", "FRED", "CPIAUCSL", false,
            "미국 소비자물가지수 전년동월비", 1);

        seedSeries("SPREAD_10Y_2Y", "FRED", 0.45, 0.42, 0.38, 0.35, 0.30, 0.26, 0.24, 0.22, 0.20, 0.18, 0.16, 0.15, 0.19);
        seedSeries("DXY", "MARKET", 101.5, 102.0, 102.8, 103.5, 104.0, 103.8, 103.2, 103.0, 102.5, 103.1, 103.9, 104.5, 104.09);
        seedSeries("WTI", "MARKET", 76.5, 74.8, 72.4, 71.2, 70.6, 73.0, 74.5, 75.8, 77.2, 76.9, 78.5, 77.95, 78.42);
        seedSeries("GOLD", "MARKET", 2450.0, 2500.0, 2550.0, 2520.0, 2600.0, 2580.0, 2620.0, 2650.0, 2680.0, 2700.0, 2740.0, 2780.0, 2750.0);
        seedSeries("CPI", "FRED", 3.5, 3.4, 3.3, 3.2, 3.4, 3.3, 3.1, 3.0, 3.2, 3.3, 3.2, 3.1, 3.0);

        latest("SPREAD_10Y_2Y", "0.19", "0.15", "0.04", "26.67", "26.67", "5.56", "-20.83", "-57.78");
        latest("DXY", "104.09", "104.5", "-0.41", "-0.39", "-0.39", "0.96", "0.86", "2.55");
        latest("WTI", "78.42", "77.95", "0.47", "0.60", "0.60", "1.98", "5.26", "2.51");
        latest("GOLD", "2750.0", "2780.0", "-30.0", "-1.08", "-1.08", "1.85", "4.96", "12.24");
        latest("CPI", "3.0", "3.1", "-0.1", "-3.23", "-3.23", "-9.09", "-3.23", "-14.29");
    }

    private IndicatorMaster indicator(String code, String name, String groupCode, String unit,
                                      String sourceCode, String seriesRef, boolean derived,
                                      String description, int displayOrder) {
        IndicatorMaster master = new IndicatorMaster();
        master.setCode(code);
        master.setName(name);
        master.setGroupCode(groupCode);
        master.setUnit(unit);
        master.setSourceCode(sourceCode);
        master.setSeriesRef(seriesRef);
        master.setDerived(derived);
        master.setDescription(description);
        master.setDisplayOrder(displayOrder);
        master.setActive(true);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        master.setCreatedAt(now);
        master.setUpdatedAt(now);
        return masterRepository.save(master);
    }

    private void seedSeries(String code, String source, double... values) {
        LocalDate base = LocalDate.of(2025, 8, 1);
        BigDecimal prev = null;
        for (int i = 0; i < values.length; i++) {
            BigDecimal current = BigDecimal.valueOf(values[i]);
            IndicatorSeries series = new IndicatorSeries();
            series.setIndicatorCode(code);
            series.setObservedAt(base.plusMonths(i).atStartOfDay().atOffset(ZoneOffset.UTC));
            series.setValue(current);
            series.setPrevValue(prev);
            if (prev != null) {
                series.setChange(current.subtract(prev));
                series.setChangePct(current.subtract(prev).multiply(BigDecimal.valueOf(100))
                    .divide(prev, 6, RoundingMode.HALF_UP));
            }
            series.setSourceCode(source);
            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
            series.setCreatedAt(now);
            series.setUpdatedAt(now);
            seriesRepository.save(series);
            prev = current;
        }
    }

    private void latest(String code, String latestValue, String prevValue, String change, String changePct,
                        String change1m, String change3m, String change6m, String change1y) {
        IndicatorLatest latest = new IndicatorLatest();
        latest.setIndicatorCode(code);
        latest.setLatestValue(new BigDecimal(latestValue));
        latest.setLatestObservedAt(LocalDate.of(2026, 8, 1).atStartOfDay().atOffset(ZoneOffset.UTC));
        latest.setPrevValue(new BigDecimal(prevValue));
        latest.setChange(new BigDecimal(change));
        latest.setChangePct(new BigDecimal(changePct));
        latest.setChange1m(new BigDecimal(change1m));
        latest.setChange3m(new BigDecimal(change3m));
        latest.setChange6m(new BigDecimal(change6m));
        latest.setChange1y(new BigDecimal(change1y));
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        latest.setSnapshotAt(now);
        latest.setUpdatedAt(now);
        latestRepository.save(latest);
    }
}
