package com.a103.backend.donation.dto.request;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonationRequest {
    private String donor;
    private Long regionId;
    private BigDecimal amount;
}