package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class SetupRegionPoolRequest {
    @Schema(description = "지역 ID", example = "101")
    private long regionId;
    @Schema(description = "최소 목표액", example = "1000000")
    private String minThreshold;
}