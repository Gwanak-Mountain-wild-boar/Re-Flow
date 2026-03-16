package com.a103.backend.blockchain.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StoreAccruedResponse {
    @Schema(description = "현재 쌓여있는 토큰 금액")
    private long returnValue;
}
