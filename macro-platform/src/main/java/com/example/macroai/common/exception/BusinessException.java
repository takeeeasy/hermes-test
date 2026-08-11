package com.example.macroai.common.exception;

import com.example.macroai.common.api.ErrorCode;
import com.example.macroai.common.api.ErrorDetail;

import java.util.Collections;
import java.util.List;

public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String message;
    private final List<ErrorDetail> details;

    public BusinessException(ErrorCode errorCode) {
        this(errorCode, errorCode.code(), Collections.emptyList());
    }

    public BusinessException(ErrorCode errorCode, String message) {
        this(errorCode, message, Collections.emptyList());
    }

    public BusinessException(ErrorCode errorCode, String message, List<ErrorDetail> details) {
        super(message);
        this.errorCode = errorCode;
        this.message = message;
        this.details = details != null ? details : Collections.emptyList();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    @Override
    public String getMessage() {
        return message;
    }

    public List<ErrorDetail> getDetails() {
        return details;
    }
}
