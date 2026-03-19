package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class CancelSpendRequest {
    @Schema(description = "소비 고유 식별자", example = "1042")
    private long spendId;
}