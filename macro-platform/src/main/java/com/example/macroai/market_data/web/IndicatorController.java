package com.example.macroai.market_data.web;

import com.example.macroai.common.api.ApiResponse;
import com.example.macroai.common.api.PageMeta;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/indicators")
public class IndicatorController {

    @GetMapping("")
    public ApiResponse<List<Map<String, Object>>> listIndicators(
            @RequestParam(required = false) String group,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        // TODO: 실제 지표 목록 조회 서비스 연동 필요
        return ApiResponse.success(Collections.emptyList(), new PageMeta(page, size, 0));
    }

    @GetMapping("/latest")
    public ApiResponse<Map<String, Object>> getLatestIndicators() {
        // TODO: 전체 최신 지표 요약 서비스 연동 필요
        Map<String, Object> dummy = Map.of(
                "rate_money", Map.of("fed_funds_rate", 4.50, "snapshot_at", "2026-08-12"),
                "fx_commodity", Map.of("usd_krw", 1345.20, "gold", 2410.0),
                "macro", Map.of("gdp_growth", 2.1, "cpi", 2.8)
        );
        return ApiResponse.success(dummy);
    }

    @GetMapping("/{code}")
    public ApiResponse<Map<String, Object>> getIndicator(@PathVariable String code) {
        // TODO: 지표 상세 조회 서비스 연동 필요
        Map<String, Object> dummy = Map.of(
                "code", code,
                "name", "dummy indicator",
                "group", "RATE_MONEY",
                "unit", "%"
        );
        return ApiResponse.success(dummy);
    }

    @GetMapping("/{code}/series")
    public ApiResponse<Map<String, Object>> getIndicatorSeries(
            @PathVariable String code,
            @RequestParam(required = false) String range,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String interval) {
        // TODO: 시계열 데이터 조회 서비스 연동 필요
        Map<String, Object> dummy = new java.util.HashMap<>();
        dummy.put("code", code);
        dummy.put("range", range != null ? range : "1Y");
        dummy.put("from", from);
        dummy.put("to", to);
        dummy.put("interval", interval != null ? interval : "daily");
        dummy.put("series", Collections.emptyList());
        return ApiResponse.success(dummy);
    }
}
