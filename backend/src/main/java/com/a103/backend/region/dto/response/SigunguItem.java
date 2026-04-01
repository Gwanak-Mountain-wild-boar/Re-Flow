package com.a103.backend.region.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record SigunguItem(
        @Schema(description = "지역 코드", example = "41135")
        Integer regionCode,
        @Schema(description = "시/군/구명", example = "성남시 분당구")
        String sigungu
) {
}
