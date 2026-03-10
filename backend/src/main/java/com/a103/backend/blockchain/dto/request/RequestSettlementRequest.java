package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class RequestSettlementRequest {
    @Schema(description = "상점 주소", example = "0xStoreAddress")
    private String storeAddress;
    @Schema(description = "정산 요청 금액", example = "50000")
    private String amount;
}