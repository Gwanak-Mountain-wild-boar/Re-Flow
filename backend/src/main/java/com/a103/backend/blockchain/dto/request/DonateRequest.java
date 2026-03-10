package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class DonateRequest {
    @Schema(description = "기부자의 수탁형 지갑 개인키 (내부 통신용)", example = "0xYourPrivateKey...")
    private String privateKey;

    @Schema(description = "기부할 대상 지역의 ID", example = "101")
    private long regionId;

    @Schema(description = "기부할 토큰 수량", example = "5000")
    private String amount;
}
