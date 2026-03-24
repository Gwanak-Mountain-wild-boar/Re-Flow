package com.a103.backend.beneficiary.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record BeneficiaryHistoryResponse(
        @Schema(description = "현재 페이지", example = "0")
        int page,
        @Schema(description = "페이지 크기", example = "10")
        int size,
        @Schema(description = "전체 개수", example = "2")
        long totalElements,
        @Schema(description = "입출금 내역 목록")
        List<BeneficiaryHistoryItem> items
) {
}
