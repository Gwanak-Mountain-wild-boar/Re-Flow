package com.a103.backend.blockchain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AllocationResponse {
    @Schema(description = "누적 부여받은 총 금액")
    private long totalAllocated;

    @Schema(description = "이미 사용된 금액")
    private long spent;

    @Schema(description = "실제 사용 가능한 잔여 금액 (totalAllocated - spent)")
    private long available;

    @Schema(description = "만료 타임스탬프")
    private long expiresAt;

    @Schema(description = "배분 정보 존재 여부")
    private boolean exists;
}
