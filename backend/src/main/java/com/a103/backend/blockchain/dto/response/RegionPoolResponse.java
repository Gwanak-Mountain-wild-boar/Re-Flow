package com.a103.backend.blockchain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegionPoolResponse {
    @Schema(description = "최소 모금 목표액")
    private long minThreshold;

    @Schema(description = "확정된 기부금 잔액 (confirmRegionDonation 후 분배 대기 중인 금액)")
    private long currentBalance;

    @Schema(description = "이월 잔액")
    private long carryOverBalance;

    @Schema(description = "대기 중인 기부 총액 (donateToRegion 후 아직 confirm/cancel 되지 않은 금액)")
    private long pendingAmount;

    @Schema(description = "풀 활성화 여부")
    private boolean active;
}
