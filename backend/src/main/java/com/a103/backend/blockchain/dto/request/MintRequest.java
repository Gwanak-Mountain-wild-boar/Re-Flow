package com.a103.backend.blockchain.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class MintRequest {
    @Schema(description = "토큰을 받을 기부자의 지갑 주소", example = "0xAb5801a7D398351b8bE11C439e05C5B3259aeC9B")
    private String toAddress;
    
    @Schema(description = "발행할 토큰 금액 (원화 결제액 기준 환산량)", example = "10000")
    private String fiatAmount;
}
