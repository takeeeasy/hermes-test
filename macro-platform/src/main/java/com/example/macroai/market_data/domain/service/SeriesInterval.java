package com.example.macroai.market_data.domain.service;

import com.example.macroai.common.InvalidParameterException;

public enum SeriesInterval {

    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly");

    private final String code;

    SeriesInterval(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static SeriesInterval fromCode(String code) {
        if (code == null || code.isBlank()) {
            return DAILY;
        }
        for (SeriesInterval interval : values()) {
            if (interval.code.equalsIgnoreCase(code)) {
                return interval;
            }
        }
        throw new InvalidParameterException(
            "요청 파라미터가 유효하지 않습니다.", "interval", "지원 간격은 daily/weekly/monthly 입니다.");
    }
}
