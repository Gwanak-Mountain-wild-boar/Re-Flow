package com.a103.backend.issuance.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class IssuanceResponse {

    private Integer transactionId;
    private String transactionType;
    private Integer fromOwnerId;
    private Integer toOwnerId;
    private String walletAddress;
    private Long tokenAmount;
    private String periodYyyymm;
    private String txHash;
    private String message;
}