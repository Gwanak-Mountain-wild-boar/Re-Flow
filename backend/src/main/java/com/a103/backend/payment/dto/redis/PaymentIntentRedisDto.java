package com.a103.backend.payment.dto.redis;

import java.math.BigDecimal;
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
    private BigDecimal amount;
    private String status;
    private String expiredAt;
    private String createdAt;
}