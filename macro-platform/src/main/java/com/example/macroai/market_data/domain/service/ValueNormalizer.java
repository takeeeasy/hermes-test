package com.example.macroai.market_data.domain.service;

import java.math.BigDecimal;

public final class ValueNormalizer {

    private ValueNormalizer() {
    }

    public static BigDecimal normalize(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }
}
