package com.a103.backend.blockchain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BalanceResponse {
    @Schema(description = "보유 중인 잊여 ERC-20 토큰 개수")
    private long returnValue;
}
