package com.a103.backend.payment.dto.response;

import java.math.BigDecimal;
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
    private BigDecimal paymentTokenAmount;
    private Long paymentCashAmount;
    private String period;
}