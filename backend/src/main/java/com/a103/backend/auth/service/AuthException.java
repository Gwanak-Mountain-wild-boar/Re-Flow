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

    public static AuthException documentRequired() {
        return new AuthException(HttpStatus.BAD_REQUEST, "증빙 서류가 필요합니다.", "DOCUMENT_REQUIRED");
    }

    public static AuthException invalidRegionCode() {
        return new AuthException(HttpStatus.BAD_REQUEST, "유효하지 않은 지역코드입니다.", "INVALID_REGION_CODE");
    }

    public static AuthException invalidStoreCategory() {
        return new AuthException(HttpStatus.BAD_REQUEST, "유효하지 않은 가맹점 카테고리입니다.", "INVALID_STORE_CATEGORY");
    }

    public static AuthException invalidAddress() {
        return new AuthException(HttpStatus.BAD_REQUEST, "유효하지 않은 주소입니다.", "INVALID_ADDRESS");
    }

    public static AuthException invalidAuthorizationHeader() {
        return new AuthException(HttpStatus.BAD_REQUEST, "유효하지 않은 인증 헤더입니다.", "INVALID_AUTHORIZATION_HEADER");
    }

    public static AuthException invalidAccessToken() {
        return new AuthException(HttpStatus.BAD_REQUEST, "유효하지 않은 액세스 토큰입니다.", "INVALID_ACCESS_TOKEN");
    }
    public static AuthException walletCreationFailed() {
        return new AuthException(HttpStatus.INTERNAL_SERVER_ERROR, "지갑 생성에 실패했습니다.", "WALLET_CREATION_FAILED");
    }

    public static AuthException walletRoleAssignmentFailed() {
        return new AuthException(HttpStatus.INTERNAL_SERVER_ERROR, "지갑 역할 부여에 실패했습니다.", "WALLET_ROLE_ASSIGNMENT_FAILED");
    }
}
