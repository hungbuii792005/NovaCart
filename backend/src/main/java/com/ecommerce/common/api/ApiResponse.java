package com.ecommerce.common.api;

import java.time.Instant;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chuẩn response dùng chung cho API")
public record ApiResponse<T>(
        @Schema(example = "true")
        boolean success,
        @Schema(example = "SUCCESS")
        String code,
        @Schema(example = "Service is healthy")
        String message,
        T data,
        Instant timestamp
) {
    public static <T> ApiResponse<T> success(String message, T data) {
        return success(ErrorCode.SUCCESS.name(), message, data);
    }

    public static <T> ApiResponse<T> success(String code, String message, T data) {
        return new ApiResponse<>(true, code, message, data, Instant.now());
    }

    public static <T> ApiResponse<T> error(String code, String message, T data) {
        return new ApiResponse<>(false, code, message, data, Instant.now());
    }
}
