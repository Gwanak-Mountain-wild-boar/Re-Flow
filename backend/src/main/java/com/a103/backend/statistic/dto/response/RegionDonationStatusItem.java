package com.a103.backend.statistic.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegionDonationStatusItem(
        @Schema(description = "시도 코드", example = "11")
        String regionCode,
        @Schema(description = "시도명", example = "서울특별시")
        String sido,
        @Schema(description = "해당 기간 총 기부 금액", example = "210000000")
        Long totalAmount,
        @Schema(description = "해당 지역 수혜자 수", example = "3500")
        Integer beneficiaryCount
) {
}
