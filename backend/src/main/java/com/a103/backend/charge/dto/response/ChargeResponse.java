package com.a103.backend.charge.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ChargeResponse {

    private Integer transactionId;
    private String transactionType;
    private Integer fromOwnerId;
    private Integer toOwnerId;
    private String walletAddress;
    private BigDecimal tokenAmount;
    private String period;
    private String txHash;
    private String message;
}