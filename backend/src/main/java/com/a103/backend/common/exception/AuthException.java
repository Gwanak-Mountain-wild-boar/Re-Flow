package com.a103.backend.common.exception;

public class AuthException extends RuntimeException {

    private AuthException(String message) {
        super(message);
    }

    public static AuthException invalidAuthorizationHeader() {
        return new AuthException("유효하지 않은 Authorization 헤더입니다.");
    }

    public static AuthException invalidAccessToken() {
        return new AuthException("유효하지 않은 Access Token입니다.");
    }
}