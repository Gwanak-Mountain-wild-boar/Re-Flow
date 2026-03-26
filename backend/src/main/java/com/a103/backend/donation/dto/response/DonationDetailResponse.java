package com.a103.backend.donation.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record DonationDetailResponse(
        @Schema(description = "Donation ID", example = "101")
        Integer donationId,

        @Schema(description = "Region code", example = "11680")
        Integer regionCode,

        @Schema(description = "Region name", example = "서울특별시 강남구")
        String regionName,

        @Schema(description = "Token amount", example = "100000")
        Long tokenAmount,

        @Schema(description = "Donation status", example = "COMPLETED")
        String status,

        @Schema(description = "Created at", example = "2026-01-18T10:11:12")
        LocalDateTime createdAt
) {
}