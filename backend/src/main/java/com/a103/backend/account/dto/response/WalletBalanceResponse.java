package com.a103.backend.account.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record WalletBalanceResponse(
        @Schema(description = "계정 상태", example = "ACTIVATED")
        String status,
        @Schema(description = "지갑 잔액", example = "5000")
        Long balance
) {
}
