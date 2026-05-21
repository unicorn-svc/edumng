package com.unicorn.edumng.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        boolean success,
        T data,
        ErrorResponse error,
        String correlationId,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(T data, String correlationId) {
        return new ApiResponse<>(true, data, null, correlationId, Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data) {
        return ok(data, null);
    }

    public static <T> ApiResponse<T> fail(ErrorResponse error, String correlationId) {
        return new ApiResponse<>(false, null, error, correlationId, Instant.now());
    }

    public static <T> ApiResponse<T> fail(ErrorResponse error) {
        return fail(error, null);
    }
}
