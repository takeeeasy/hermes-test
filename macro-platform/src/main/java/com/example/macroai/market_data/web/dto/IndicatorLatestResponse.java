package com.example.macroai.market_data.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record IndicatorLatestResponse(
    BigDecimal value,
    OffsetDateTime observedAt,
    BigDecimal prevValue,
    BigDecimal change,
    BigDecimal changePct,
    BigDecimal change1m,
    BigDecimal change3m,
    BigDecimal change6m,
    BigDecimal change1y,
    BigDecimal change5y
) {
}
