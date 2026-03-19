package com.a103.backend.auth.service;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class AuthException extends RuntimeException {
    private final HttpStatus status;
    private final String errorCode;

    private AuthException(HttpStatus status, String message, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public static AuthException userNotFound() {
        return new AuthException(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다.", "USER_NOT_FOUND");
    }

    public static AuthException invalidPassword() {
        return new AuthException(HttpStatus.UNAUTHORIZED, "비밀번호가 잘못되었습니다.", "INVALID_PASSWORD");
    }

    public static AuthException emailAlreadyExists() {
        return new AuthException(HttpStatus.BAD_REQUEST, "이미 가입된 이메일입니다.", "EMAIL_ALREADY_EXISTS");
    }
}
