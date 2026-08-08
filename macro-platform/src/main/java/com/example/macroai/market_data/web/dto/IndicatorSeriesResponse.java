package com.example.macroai.market_data.web.dto;

import java.util.List;

public record IndicatorSeriesResponse(
    String code,
    String name,
    String unit,
    String range,
    List<SeriesPointResponse> points
) {
}
