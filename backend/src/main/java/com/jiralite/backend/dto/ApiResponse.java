package com.jiralite.backend.dto;

public record ApiResponse<T>(boolean success, T data, ErrorResponse error){

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null);
    }

    public static <T> ApiResponse<T> error(ErrorResponse error) {
        return new ApiResponse<>(false, null, error);
    }
}
