package com.example.macroai.common.exception;

import com.example.macroai.common.api.ErrorCode;

public class UnprocessableEntityException extends BusinessException {

    public UnprocessableEntityException(String message) {
        super(ErrorCode.UNPROCESSABLE_ENTITY, message);
    }
}
