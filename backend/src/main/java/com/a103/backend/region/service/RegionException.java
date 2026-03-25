package com.a103.backend.region.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class RegionException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    private RegionException(HttpStatus status, String message, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static RegionException notFound() {
        return new RegionException(HttpStatus.NOT_FOUND, "Region not found", "NOT_FOUND");
    }

    public static RegionException invalidAddress() {
        return new RegionException(HttpStatus.NOT_FOUND, "Region not found", "NOT_FOUND");
    }
}