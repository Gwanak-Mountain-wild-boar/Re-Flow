package com.a103.backend.beneficiary.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record BeneficiaryHistoryItem(
        @Schema(description = "거래 ID", example = "101")
        Integer transactionId,
        @Schema(description = "가맹점명", example = "바나프레소 역삼점")
        String storeName,
        @Schema(description = "토큰 금액", example = "10000")
        Long tokenAmount,
        @Schema(description = "생성 일시", example = "2026-01-18T10:11:12")
        LocalDateTime createdAt
) {
}
