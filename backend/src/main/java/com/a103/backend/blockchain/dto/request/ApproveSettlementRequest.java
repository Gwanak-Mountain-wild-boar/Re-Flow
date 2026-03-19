package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class ApproveSettlementRequest {
    @Schema(description = "정산 요청 ID", example = "1")
    private long settlementId;
}