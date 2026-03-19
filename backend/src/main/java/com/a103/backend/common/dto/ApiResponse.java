package com.a103.backend.common.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;

@Getter
@JsonPropertyOrder({"isSuccess", "message", "result"})
public class ApiResponse<T> {
    private final boolean isSuccess;
    private final String message;
    private final T result;

    private ApiResponse(boolean isSuccess, String message, T result) {
        this.isSuccess = isSuccess;
        this.message = message;
        this.result = result;
    }

    public static <T> ApiResponse<T> ok(String message, T result) {
        return new ApiResponse<>(true, message, result);
    }
}
