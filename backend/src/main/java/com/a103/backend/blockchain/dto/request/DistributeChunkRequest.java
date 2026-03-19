package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class DistributeChunkRequest {
    @Schema(description = "지역 ID", example = "101")
    private long regionId;

    @Schema(description = "이번 청크의 수혜자 지갑 주소 목록")
    private List<String> beneficiaries;

    @Schema(description = "수혜자 1인당 지급할 토큰 금액 (백엔드에서 계산)", example = "1000")
    private String amountPerPerson;
}
