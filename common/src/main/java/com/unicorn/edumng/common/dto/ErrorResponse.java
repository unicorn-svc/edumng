package com.unicorn.edumng.common.dto;

import com.unicorn.edumng.common.exception.ErrorCode;

import java.time.Instant;

public record ErrorResponse(
        String code,
        String message,
        String detail,
        String correlationId,
        Instant timestamp
) {
    public static ErrorResponse of(ErrorCode errorCode, String detail, String correlationId) {
        return new ErrorResponse(
                errorCode.name(),
                errorCode.getMessage(),
                detail,
                correlationId,
                Instant.now()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, String correlationId) {
        return of(errorCode, null, correlationId);
    }
}
