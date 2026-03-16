package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class MintRequest {
    @Schema(description = "기부자 지갑 주소", example = "0xDonorWallet")
    private String donor;

    @Schema(description = "발행할 토큰 양", example = "50000")
    private String amount;
}
