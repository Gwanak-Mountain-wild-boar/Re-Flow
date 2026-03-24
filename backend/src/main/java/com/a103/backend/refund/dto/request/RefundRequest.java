package com.a103.backend.refund.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
public class RefundRequest {
    private BigDecimal refundTokenAmount;
    private String pinCode;
}