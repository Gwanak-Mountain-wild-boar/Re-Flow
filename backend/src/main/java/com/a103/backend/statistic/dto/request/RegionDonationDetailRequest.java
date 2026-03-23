package com.a103.backend.statistic.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record RegionDonationDetailRequest(
        @Schema(description = "지역 코드", example = "11680")
        @NotBlank
        @Pattern(regexp = "^\\d{5}$", message = "regionCode는 5자리 숫자여야 합니다.")
        String regionCode,
        @Schema(description = "조회 기간(YYYYMM)", example = "202603")
        @NotNull Integer period
) {
}
