package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class SettlementRequest {
    @Schema(description = "스마트 컨트랙트 상의 정산 요청 ID", example = "1")
    private String settlementId;
}
