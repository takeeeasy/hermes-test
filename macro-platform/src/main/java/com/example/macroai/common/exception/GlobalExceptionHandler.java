package com.example.macroai.common.exception;

import com.example.macroai.common.api.ApiResponse;
import com.example.macroai.common.api.ErrorCode;
import com.example.macroai.common.api.ErrorDetail;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        HttpStatus status = ex.getErrorCode().getHttpStatus();
        ApiResponse<Void> body;
        if (ex.getDetails() == null || ex.getDetails().isEmpty()) {
            body = ApiResponse.error(ex.getErrorCode(), ex.getMessage());
        } else {
            body = ApiResponse.error(ex.getErrorCode(), ex.getMessage(), ex.getDetails());
        }
        return ResponseEntity.status(status).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        List<ErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toErrorDetail)
                .collect(Collectors.toList());
        return ResponseEntity.badRequest().body(
                ApiResponse.error(ErrorCode.INVALID_PARAMETER, "요청 파라미터 검증 실패", details));
    }

    private ErrorDetail toErrorDetail(FieldError fieldError) {
        return new ErrorDetail(fieldError.getField(), fieldError.getDefaultMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(ConstraintViolationException ex) {
        List<ErrorDetail> details = ex.getConstraintViolations().stream()
                .map(this::toErrorDetail)
                .collect(Collectors.toList());
        return ResponseEntity.badRequest().body(
                ApiResponse.error(ErrorCode.INVALID_PARAMETER, "요청 파라미터 검증 실패", details));
    }

    private ErrorDetail toErrorDetail(ConstraintViolation<?> violation) {
        String propertyPath = violation.getPropertyPath().toString();
        int lastDot = propertyPath.lastIndexOf('.');
        String field = lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
        return new ErrorDetail(field, violation.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ApiResponse.error(ErrorCode.INVALID_REQUEST, "요청 본문이 잘못되었습니다"));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingServletRequestParameterException(
            MissingServletRequestParameterException ex) {
        ErrorDetail detail = new ErrorDetail(ex.getParameterName(), "필수 파라미터입니다");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
                ApiResponse.error(ErrorCode.INVALID_PARAMETER, "필수 파라미터가 누락되었습니다", List.of(detail)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                ApiResponse.error(ErrorCode.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다"));
    }
}
