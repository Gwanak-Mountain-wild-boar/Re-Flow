package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class ConfirmRegionDonationBatchRequest {
    @Schema(description = "일괄 확정할 기부 내역 ID 목록", example = "[1, 2, 3]")
    private List<Long> donationIds;
}
