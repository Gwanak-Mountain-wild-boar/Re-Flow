package com.a103.backend.region.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record SidoListResponse(
        @Schema(description = "시/도 목록")
        List<String> sidos
) {
}
