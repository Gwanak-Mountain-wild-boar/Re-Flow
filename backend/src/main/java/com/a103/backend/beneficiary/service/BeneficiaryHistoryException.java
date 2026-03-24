package com.a103.backend.beneficiary.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BeneficiaryHistoryException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public BeneficiaryHistoryException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public static BeneficiaryHistoryException invalidAuthorizationHeader() {
        return new BeneficiaryHistoryException("INVALID_AUTHORIZATION", "유효하지 않은 Authorization 헤더입니다.", HttpStatus.BAD_REQUEST);
    }

    public static BeneficiaryHistoryException invalidAccessToken() {
        return new BeneficiaryHistoryException("INVALID_ACCESS_TOKEN", "유효하지 않은 access token입니다.", HttpStatus.BAD_REQUEST);
    }

    public static BeneficiaryHistoryException invalidPageRequest() {
        return new BeneficiaryHistoryException("INVALID_PAGE_REQUEST", "page와 size는 0 이상이어야 합니다.", HttpStatus.BAD_REQUEST);
    }

    public static BeneficiaryHistoryException invalidPeriod() {
        return new BeneficiaryHistoryException("INVALID_PERIOD", "period는 YYYYMM 형식이어야 합니다.", HttpStatus.BAD_REQUEST);
    }
}
