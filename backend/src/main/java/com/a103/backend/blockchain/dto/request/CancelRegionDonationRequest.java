package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class CancelRegionDonationRequest {
    @Schema(description = "취소할 기부 고유 식별자", example = "15")
    private long donationId;
}