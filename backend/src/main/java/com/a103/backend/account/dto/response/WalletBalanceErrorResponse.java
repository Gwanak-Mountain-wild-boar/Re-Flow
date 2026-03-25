package com.a103.backend.account.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record WalletBalanceErrorResponse(
        @Schema(description = "오류 코드", example = "WALLET_NOT_FOUND")
        String code,
        @Schema(description = "오류 메시지", example = "지갑을 찾을 수 없습니다.")
        String message
) {
}
