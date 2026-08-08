package com.example.macroai.common;

import java.util.List;

public record ApiError(String code, String message, List<FieldErrorItem> details) {

    public ApiError {
        details = details == null ? List.of() : details;
    }

    public static ApiError of(String code, String message) {
        return new ApiError(code, message, List.of());
    }

    public static ApiError of(String code, String message, List<FieldErrorItem> details) {
        return new ApiError(code, message, details);
    }

    public record FieldErrorItem(String field, String reason) {
    }
}
