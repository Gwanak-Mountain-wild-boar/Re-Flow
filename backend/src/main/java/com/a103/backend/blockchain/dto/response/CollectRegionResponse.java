package com.a103.backend.blockchain.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CollectRegionResponse {
    @Schema(description = "트랜잭션 해시")
    private String txHash;

    @Schema(description = "지역 ID")
    private long regionId;

    @Schema(description = "잠금된(분배용) 총 토큰 금액 (COLLECTED 상태) 또는 이월 금액 (CARRIED_OVER 상태)")
    private long amount;

    @Schema(description = "처리 결과: COLLECTED(분배 진행 가능) 또는 CARRIED_OVER(최소 목표액 미달, 이월)")
    private String status;

    public static CollectRegionResponse collected(String txHash, long regionId, long lockedAmount) {
        return new CollectRegionResponse(txHash, regionId, lockedAmount, "COLLECTED");
    }

    public static CollectRegionResponse carriedOver(String txHash, long regionId, long carryOverAmount) {
        return new CollectRegionResponse(txHash, regionId, carryOverAmount, "CARRIED_OVER");
    }
}
