package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class RequestSettlementRequest {
    @Schema(description = "환급 요청 상점(merchant) 지갑 주소", example = "0xMerchantWallet")
    private String merchant;
    @Schema(description = "환급받을 토큰 수량", example = "50000")
    private String amount;
}