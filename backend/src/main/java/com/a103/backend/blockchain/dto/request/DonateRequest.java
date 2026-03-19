package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class DonateRequest {
    @Schema(description = "기부자 지갑 주소", example = "0xDonorWallet")
    private String donor;

    @Schema(description = "기부할 지역ID", example = "11010")
    private long regionId;

    @Schema(description = "기부할 토큰 수량", example = "10000")
    private String amount;
}
