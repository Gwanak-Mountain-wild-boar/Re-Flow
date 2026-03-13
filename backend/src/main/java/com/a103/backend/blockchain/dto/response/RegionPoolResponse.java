package com.a103.backend.blockchain.dto.response;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class RegionPoolResponse {
    @Schema(description = "지역 ID")
    private long regionId;
    @Schema(description = "총 보유 잔액 (현재 잔액 + 이월금)")
    private String totalBalance;
}