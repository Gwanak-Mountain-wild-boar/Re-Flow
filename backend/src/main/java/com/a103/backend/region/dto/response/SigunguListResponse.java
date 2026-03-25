package com.a103.backend.region.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record SigunguListResponse(
        @Schema(description = "시/도명", example = "경기도")
        String sido,
        @Schema(description = "시/군/구 목록")
        List<SigunguItem> sigungus
) {
}
