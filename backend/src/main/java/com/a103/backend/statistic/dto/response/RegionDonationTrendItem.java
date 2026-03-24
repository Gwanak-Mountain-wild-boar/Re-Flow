package com.a103.backend.statistic.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegionDonationTrendItem(
        @Schema(description = "기간(YYYYMM)", example = "202603")
        Integer period,
        @Schema(description = "누적 기부 금액", example = "210000000")
        Long totalAmount,
        @Schema(description = "누적 기부 건수", example = "3500")
        Integer donationCount,
        @Schema(description = "누적 참여 가맹점 수", example = "120")
        Integer storeCount
) {
}
