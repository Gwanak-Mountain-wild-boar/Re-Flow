package com.a103.backend.donation.dto.response;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonationResponse {
    private boolean status;
    private String transactionHash;
    private Long donationId;
    private String donor;
    private Long regionId;
    private BigDecimal amount;
}