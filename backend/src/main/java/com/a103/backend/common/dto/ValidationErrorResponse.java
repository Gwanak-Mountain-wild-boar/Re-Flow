package com.a103.backend.common.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;

@Getter
@JsonPropertyOrder({"isSuccess", "message"})
public class ValidationErrorResponse {
    private final boolean isSuccess;
    private final String message;

    public ValidationErrorResponse(String message) {
        this.isSuccess = false;
        this.message = message;
    }
}
