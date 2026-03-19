package com.a103.backend.blockchain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DistributeChunkResponse {
    @Schema(description = "트랜잭션 해시")
    private String txHash;

    @Schema(description = "지역 ID")
    private long regionId;

    @Schema(description = "이번 청크에서 분배된 수혜자 수")
    private long count;

    @Schema(description = "1인당 지급된 토큰 금액")
    private long amountPerPerson;
}
