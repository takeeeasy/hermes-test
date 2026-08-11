package com.example.macroai.market_data.web;

import com.example.macroai.common.api.ApiResponse;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> getOverview() {
        // TODO: 대시보드 통합 뷰 서비스 연동 필요
        Map<String, Object> dummy = Map.of(
                "groups", Map.of(
                        "RATE_MONEY", Map.of(
                                "fed_funds_rate", 4.50,
                                "kr_benchmark_rate", 3.00
                        ),
                        "FX_COMMODITY", Map.of(
                                "usd_krw", 1345.20,
                                "gold", 2410.0
                        ),
                        "MACRO", Map.of(
                                "gdp_growth", 2.1,
                                "cpi", 2.8,
                                "unemployment", 3.7
                        )
                ),
                "updated_at", "2026-08-12T00:00:00Z"
        );
        return ApiResponse.success(dummy);
    }
}
