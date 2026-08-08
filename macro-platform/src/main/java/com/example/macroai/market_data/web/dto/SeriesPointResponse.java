package com.example.macroai.market_data.web.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SeriesPointResponse(
    OffsetDateTime observedAt,
    BigDecimal value,
    BigDecimal prevValue,
    BigDecimal change,
    BigDecimal changePct
) {
}
