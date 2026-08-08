package com.example.macroai.common;

import java.util.List;

public class ResourceNotFoundException extends ApiException {

    private final List<ApiError.FieldErrorItem> details;

    public ResourceNotFoundException(String message) {
        super("RESOURCE_NOT_FOUND", message);
        this.details = List.of();
    }

    public ResourceNotFoundException(String message, String field, String reason) {
        super("RESOURCE_NOT_FOUND", message);
        this.details = List.of(new ApiError.FieldErrorItem(field, reason));
    }

    public List<ApiError.FieldErrorItem> getDetails() {
        return details;
    }
}
