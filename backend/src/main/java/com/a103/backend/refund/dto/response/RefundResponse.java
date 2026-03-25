package com.a103.backend.refund.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class RefundResponse {
    private Integer transactionId;
    private String onchainTxHash;
    private BigDecimal refundTokenAmount;
    private Long refundCashAmount;
    private String period;
    private Integer senderId;
    private Integer receiverId;
    private String transactionType;
}