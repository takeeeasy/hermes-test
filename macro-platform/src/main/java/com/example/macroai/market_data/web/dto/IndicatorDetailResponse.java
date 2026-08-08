package com.example.macroai.market_data.web.dto;

public record IndicatorDetailResponse(
    String code,
    String name,
    String groupCode,
    String unit,
    String sourceCode,
    String seriesRef,
    boolean isDerived,
    String description,
    IndicatorLatestResponse latest
) {
}
