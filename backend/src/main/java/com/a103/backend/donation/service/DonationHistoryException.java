package com.a103.backend.donation.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class DonationHistoryException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public DonationHistoryException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public static DonationHistoryException invalidAuthorizationHeader() {
        return new DonationHistoryException("INVALID_AUTHORIZATION", "유효하지 않은 Authorization 헤더입니다.", HttpStatus.BAD_REQUEST);
    }

    public static DonationHistoryException invalidAccessToken() {
        return new DonationHistoryException("INVALID_ACCESS_TOKEN", "유효하지 않은 access token입니다.", HttpStatus.BAD_REQUEST);
    }

    public static DonationHistoryException invalidPageRequest() {
        return new DonationHistoryException("INVALID_PAGE_REQUEST", "page와 size는 0 이상이어야 합니다.", HttpStatus.BAD_REQUEST);
    }
}
