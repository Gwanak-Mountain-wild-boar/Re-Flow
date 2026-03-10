package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class SpendRequest {
    @Schema(description = "식사한 수혜아동의 수탁형 지갑 개인키 (내부 통신용)", example = "0xChildPrivateKey...")
    private String privateKey;

    @Schema(description = "상점 지갑 주소", example = "0xStoreWalletAddress")
    private String storeAddress;

    @Schema(description = "소속 지역 ID", example = "101")
    private long regionId;

    @Schema(description = "결제된 금액", example = "8000")
    private String amount;
}
