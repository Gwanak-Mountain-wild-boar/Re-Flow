package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class CancelSpendRequest {
    @Schema(description = "요청자(수혜자 또는 상점) 주소", example = "0xAddress")
    private String callerAddress;
    @Schema(description = "결제 내역 ID", example = "1")
    private long spendId;
}