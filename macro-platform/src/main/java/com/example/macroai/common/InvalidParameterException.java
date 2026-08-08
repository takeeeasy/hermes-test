package com.example.macroai.common;

import java.util.List;

public class InvalidParameterException extends ApiException {

    private final List<ApiError.FieldErrorItem> details;

    public InvalidParameterException(String message) {
        super("INVALID_PARAMETER", message);
        this.details = List.of();
    }

    public InvalidParameterException(String message, String field, String reason) {
        super("INVALID_PARAMETER", message);
        this.details = List.of(new ApiError.FieldErrorItem(field, reason));
    }

    public InvalidParameterException(String message, List<ApiError.FieldErrorItem> details) {
        super("INVALID_PARAMETER", message);
        this.details = details;
    }

    public List<ApiError.FieldErrorItem> getDetails() {
        return details;
    }
}
