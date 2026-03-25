package com.a103.backend.payment.dto.response;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentCreateResponse {
    private String paymentId;
    private String status;
    private String createdAt;
    private String expiredAt;
}