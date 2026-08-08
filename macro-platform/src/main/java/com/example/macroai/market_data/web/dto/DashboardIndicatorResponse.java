package com.example.macroai.market_data.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record DashboardIndicatorResponse(
    String code,
    String name,
    String unit,
    BigDecimal latestValue,
    OffsetDateTime latestObservedAt,
    BigDecimal prevValue,
    BigDecimal change,
    BigDecimal changePct
) {
}
