package com.a103.backend.statistic.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record RegionDonationStatusResponse(
        @Schema(description = "시도별 기부 현황 목록")
        List<RegionDonationStatusItem> regions
) {
}
