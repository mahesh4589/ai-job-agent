package com.api.matching_service.dto;

public record ApiResponse<T>(boolean success, String message, T data, int statusCode) {
    public static <T> ApiResponse<T> success(String message, T data, int code) {
        return new ApiResponse<>(true, message, data, code);
    }
    public static <T> ApiResponse<T> error(String message, int code) {
        return new ApiResponse<>(false, message, null, code);
    }
}
