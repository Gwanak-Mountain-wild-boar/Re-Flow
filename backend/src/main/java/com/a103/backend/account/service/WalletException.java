package com.a103.backend.account.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class WalletException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public WalletException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public static WalletException walletNotFound() {
        return new WalletException("WALLET_NOT_FOUND", "지갑을 찾을 수 없습니다.", HttpStatus.BAD_REQUEST);
    }

    public static WalletException invalidAuthorizationHeader() {
        return new WalletException("INVALID_AUTHORIZATION", "유효하지 않은 Authorization 헤더입니다.", HttpStatus.BAD_REQUEST);
    }

    public static WalletException invalidAccessToken() {
        return new WalletException("INVALID_ACCESS_TOKEN", "유효하지 않은 access token입니다.", HttpStatus.BAD_REQUEST);
    }
}
