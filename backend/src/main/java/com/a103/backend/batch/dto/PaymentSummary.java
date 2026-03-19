package com.a103.backend.batch.dto;

public record PaymentSummary(
        Integer storeId,
        Long totalTokenAmount
) {
}
