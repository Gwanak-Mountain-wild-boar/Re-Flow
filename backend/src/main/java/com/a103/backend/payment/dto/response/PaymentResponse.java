package com.a103.backend.payment.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {
    private Integer transactionId;
    private String onchainTxHash;
    private Integer senderId;
    private Integer receiverId;
    private String transactionType;
    private Long amount;
    private String period;
}