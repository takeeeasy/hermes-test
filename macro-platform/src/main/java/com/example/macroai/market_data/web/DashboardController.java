package com.example.macroai.market_data.web;

import com.example.macroai.common.ApiResponse;
import com.example.macroai.market_data.application.DashboardService;
import com.example.macroai.market_data.application.PagedResult;
import com.example.macroai.market_data.web.dto.DashboardOverviewResponse;
import com.example.macroai.market_data.web.dto.IndicatorDetailResponse;
import com.example.macroai.market_data.web.dto.IndicatorListResponse;
import com.example.macroai.market_data.web.dto.IndicatorSeriesResponse;
import com.example.macroai.market_data.web.dto.LatestSummaryResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/indicators")
    public ApiResponse<IndicatorListResponse> getIndicators(
        @RequestParam(required = false) String group,
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(defaultValue = "20") int size) {
        PagedResult<IndicatorListResponse> result = dashboardService.getIndicators(group, keyword, page, size);
        return ApiResponse.ok(result.data(), result.meta());
    }

    @GetMapping("/indicators/latest")
    public ApiResponse<LatestSummaryResponse> getLatestIndicators() {
        return ApiResponse.ok(dashboardService.getLatestIndicators());
    }

    @GetMapping("/indicators/{code}")
    public ApiResponse<IndicatorDetailResponse> getIndicator(@PathVariable String code) {
        return ApiResponse.ok(dashboardService.getIndicatorDetail(code));
    }

    @GetMapping("/indicators/{code}/series")
    public ApiResponse<IndicatorSeriesResponse> getIndicatorSeries(
        @PathVariable String code,
        @RequestParam(required = false) String range,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(required = false, defaultValue = "daily") String interval) {
        return ApiResponse.ok(dashboardService.getIndicatorSeries(code, range, from, to, interval));
    }

    @GetMapping("/dashboard/overview")
    public ApiResponse<DashboardOverviewResponse> getDashboardOverview() {
        return ApiResponse.ok(dashboardService.getDashboardOverview());
    }
}
