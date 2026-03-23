package com.a103.backend.statistic.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record RegionDonationStatusRequest(
        @Schema(description = "조회 기간(YYYYMM)", example = "202603")
        @NotNull Integer period
) {
}
