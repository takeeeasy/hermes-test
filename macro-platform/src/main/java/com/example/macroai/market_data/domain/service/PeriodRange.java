package com.example.macroai.market_data.domain.service;

import com.example.macroai.common.InvalidParameterException;
import java.time.Period;

public enum PeriodRange {

    ONE_MONTH("1M", Period.ofMonths(1)),
    THREE_MONTHS("3M", Period.ofMonths(3)),
    SIX_MONTHS("6M", Period.ofMonths(6)),
    ONE_YEAR("1Y", Period.ofYears(1)),
    FIVE_YEARS("5Y", Period.ofYears(5));

    private final String code;
    private final Period period;

    PeriodRange(String code, Period period) {
        this.code = code;
        this.period = period;
    }

    public String getCode() {
        return code;
    }

    public Period getPeriod() {
        return period;
    }

    public static PeriodRange fromCode(String code) {
        if (code == null || code.isBlank()) {
            return ONE_YEAR;
        }
        for (PeriodRange range : values()) {
            if (range.code.equalsIgnoreCase(code)) {
                return range;
            }
        }
        throw new InvalidParameterException(
            "요청 파라미터가 유효하지 않습니다.", "range", "지원 기간은 1M/3M/6M/1Y/5Y 입니다.");
    }
}
