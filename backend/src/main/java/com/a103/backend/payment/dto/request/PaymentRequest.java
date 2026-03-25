package com.a103.backend.payment.dto.request;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentRequest {
    private Integer storeUserId;
    private BigDecimal amount;
    private String period;
    private String pinCode;
    private String paymentId;
}