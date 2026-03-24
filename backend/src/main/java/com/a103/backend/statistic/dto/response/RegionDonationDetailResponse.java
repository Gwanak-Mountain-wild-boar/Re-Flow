package com.a103.backend.statistic.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record RegionDonationDetailResponse(
        @Schema(description = "지역 코드", example = "11680")
        String regionCode,
        @Schema(description = "시/도명", example = "경기도")
        String sido,
        @Schema(description = "시/군/구명", example = "성남시 분당구")
        String sigungu,
        @Schema(description = "누적 기부 금액", example = "10000000")
        Long totalAmount,
        @Schema(description = "누적 기부 건수", example = "3500")
        Integer donationCount,
        @Schema(description = "수혜자 수", example = "500")
        Integer beneficiaryCount,
        @Schema(description = "참여 가맹점 수", example = "120")
        Integer storeCount,
        @Schema(description = "월별 누적 추이")
        List<RegionDonationTrendItem> trends
) {
}
