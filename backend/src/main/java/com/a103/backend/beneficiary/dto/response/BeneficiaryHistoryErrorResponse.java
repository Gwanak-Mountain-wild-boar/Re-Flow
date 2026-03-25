package com.a103.backend.beneficiary.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record BeneficiaryHistoryErrorResponse(
        @Schema(description = "에러 코드", example = "INVALID_ACCESS_TOKEN")
        String code,
        @Schema(description = "에러 메시지", example = "유효하지 않은 access token입니다.")
        String message
) {
}
