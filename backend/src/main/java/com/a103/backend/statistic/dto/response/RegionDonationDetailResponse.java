package com.a103.backend.statistic.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegionDonationDetailResponse(
        @Schema(description = "지역 코드", example = "11680")
        String regionCode,
        @Schema(description = "시도명", example = "서울특별시")
        String sido,
        @Schema(description = "시군구명", example = "강남구")
        String sigungu,
        @Schema(description = "조회 기간(YYYYMM)", example = "202603")
        Integer period,
        @Schema(description = "해당 기간 총 기부 금액", example = "10000000")
        Long totalAmount,
        @Schema(description = "해당 지역 수혜자 수", example = "500")
        Integer beneficiaryCount
) {
}
