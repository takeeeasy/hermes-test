package com.example.macroai.market_data.web.dto;

public record IndicatorListItemResponse(
    String code,
    String name,
    String groupCode,
    String unit,
    String sourceCode,
    boolean isDerived,
    String description,
    int displayOrder,
    IndicatorLatestResponse latest
) {
}
