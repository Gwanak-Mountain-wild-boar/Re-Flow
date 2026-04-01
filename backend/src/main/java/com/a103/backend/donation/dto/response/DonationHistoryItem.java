package com.a103.backend.donation.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record DonationHistoryItem(
        @Schema(description = "기부 식별자", example = "101")
        Integer donationId,

        @Schema(description = "지역 코드", example = "11680")
        Integer regionCode,

        @Schema(description = "지역명", example = "서울특별시 강남구")
        String regionName,

        @Schema(description = "기부 토큰 수량", example = "100000")
        Long tokenAmount,

        @Schema(description = "기부 상태", example = "COMPLETED")
        String status,

        @Schema(description = "생성일시", example = "2026-01-18T10:11:12")
        LocalDateTime createdAt
) {
}