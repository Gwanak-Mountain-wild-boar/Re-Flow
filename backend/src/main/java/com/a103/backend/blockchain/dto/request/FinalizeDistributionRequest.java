package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class FinalizeDistributionRequest {
    @Schema(description = "지역 ID", example = "101")
    private long regionId;
}
