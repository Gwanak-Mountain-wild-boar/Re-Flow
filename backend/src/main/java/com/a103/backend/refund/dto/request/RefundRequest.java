package com.a103.backend.refund.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class RefundRequest {
    private Integer chargeTransactionId;
    private String pinCode;
}