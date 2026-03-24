package com.a103.backend.payment.dto.redis;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentIntentRedisDto {
    private String paymentId;
    private String storeId;
    private String storeName;
    private Long amount;
    private String status;      // pending, completed, expired
    private String expiredAt;   // ISO-8601
    private String createdAt;   // ISO-8601
}