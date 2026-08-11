package com.example.macroai.common.exception;

import com.example.macroai.common.api.ErrorCode;

public class UpstreamErrorException extends BusinessException {

    public UpstreamErrorException(String message) {
        super(ErrorCode.UPSTREAM_ERROR, message);
    }
}
