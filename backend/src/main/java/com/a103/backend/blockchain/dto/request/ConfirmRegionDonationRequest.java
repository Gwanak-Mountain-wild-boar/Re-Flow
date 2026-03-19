package com.a103.backend.blockchain.dto.request;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
@Data
public class ConfirmRegionDonationRequest {
    @Schema(description = "기부 내역 ID", example = "1")
    private long donationId;
}