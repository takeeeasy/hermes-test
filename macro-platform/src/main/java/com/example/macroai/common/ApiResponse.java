package com.example.macroai.common;

import java.util.Map;

public record ApiResponse<T>(boolean success, T data, ApiError error, Object meta) {

    public ApiResponse {
        meta = meta == null ? Map.of() : meta;
    }

    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null, Map.of());
    }

    public static <T> ApiResponse<T> ok(T data, Object meta) {
        return new ApiResponse<>(true, data, null, meta);
    }

    public static <T> ApiResponse<T> error(ApiError error) {
        return new ApiResponse<>(false, null, error, Map.of());
    }
}
