package com.a103.backend.transaction;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    ACCOUNT_NOT_FOUND(HttpStatus.NOT_FOUND, "계정을 찾을 수 없습니다."),
    BENEFICIARY_REGION_NOT_FOUND(HttpStatus.BAD_REQUEST, "수혜자 지역 정보가 없습니다."),
    INVALID_BENEFICIARY_ROLE(HttpStatus.BAD_REQUEST, "수혜자 역할이 아닙니다."),
    INVALID_STORE_ROLE(HttpStatus.BAD_REQUEST, "가맹점 역할이 아닙니다."),
    ACCOUNT_NOT_ACTIVE(HttpStatus.BAD_REQUEST, "비활성 계정입니다."),
    IDEMPOTENCY_KEY_REQUIRED(HttpStatus.BAD_REQUEST, "Idempotency-Key가 필요합니다."),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "중복 요청입니다."),
    BLOCKCHAIN_TX_FAILED(HttpStatus.BAD_GATEWAY, "블록체인 트랜잭션에 실패했습니다.");

    private final HttpStatus status;
    private final String message;
}