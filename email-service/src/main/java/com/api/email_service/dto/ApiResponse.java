package com.api.email_service.dto;

public record ApiResponse<T>(boolean success, String message, T data, int statusCode) {
    public static <T> ApiResponse<T> success(String message, T data, int code) {
        return new ApiResponse<>(true, message, data, code);
    }
}
