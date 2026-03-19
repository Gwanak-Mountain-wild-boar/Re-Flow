package com.a103.backend.batch.dto;

import java.math.BigDecimal;

public record PaymentSummary(
        Integer storeId,
        BigDecimal totalTokenAmount
) {
}
