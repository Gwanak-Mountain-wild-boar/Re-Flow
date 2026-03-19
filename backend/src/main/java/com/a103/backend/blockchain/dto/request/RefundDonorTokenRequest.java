package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class RefundDonorTokenRequest {
    @Schema(description = "환불받을 기부자 지갑 주소", example = "0xDonorWallet")
    private String donor;

    @Schema(description = "소각할 토큰 수량 (환불 금액, 원화와 1:1)", example = "10000")
    private String amount;
}
