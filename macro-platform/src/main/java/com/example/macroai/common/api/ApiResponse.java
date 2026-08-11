package com.example.macroai.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.Collections;
import java.util.List;

@JsonPropertyOrder({"success", "data", "error", "meta"})
public class ApiResponse<T> {

    private final boolean success;
    private final T data;
    private final ErrorBody error;

    @JsonInclude(JsonInclude.Include.ALWAYS)
    private final Object meta;

    private ApiResponse(boolean success, T data, ErrorBody error, Object meta) {
        this.success = success;
        this.data = data;
        this.error = error;
        this.meta = meta;
    }

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, Collections.emptyMap());
    }

    public static <T> ApiResponse<T> success(T data, PageMeta meta) {
        return new ApiResponse<>(true, data, null, meta);
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message) {
        return new ApiResponse<>(false, null,
                new ErrorBody(errorCode.code(), message, Collections.emptyList()),
                null);
    }

    public static ApiResponse<Void> error(ErrorCode errorCode, String message, List<ErrorDetail> details) {
        return new ApiResponse<>(false, null,
                new ErrorBody(errorCode.code(), message, details),
                null);
    }

    public boolean isSuccess() {
        return success;
    }

    public T getData() {
        return data;
    }

    public ErrorBody getError() {
        return error;
    }

    public Object getMeta() {
        return meta != null ? meta : Collections.emptyMap();
    }

    public static class ErrorBody {

        private final String code;
        private final String message;
        private final List<ErrorDetail> details;

        public ErrorBody(String code, String message, List<ErrorDetail> details) {
            this.code = code;
            this.message = message;
            this.details = details;
        }

        public String getCode() {
            return code;
        }

        public String getMessage() {
            return message;
        }

        public List<ErrorDetail> getDetails() {
            return details;
        }
    }
}
