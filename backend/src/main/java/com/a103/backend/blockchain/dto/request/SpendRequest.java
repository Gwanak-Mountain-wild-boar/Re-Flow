package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class SpendRequest {
    @Schema(description = "결제하는 수혜자 지갑 주소", example = "0xBeneficiaryWallet")
    private String beneficiary;

    @Schema(description = "지역 ID", example = "11010")
    private long regionId;

    @Schema(description = "토큰을 받을 상점 지갑 주소", example = "0xStoreWallet")
    private String store;

    @Schema(description = "결제할 토큰 수", example = "8000")
    private String amount;
}
