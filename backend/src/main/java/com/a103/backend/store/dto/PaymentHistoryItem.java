package com.a103.backend.store.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentHistoryItem(
        Integer transactionId,
        Integer userId,
        BigDecimal tokenAmount,
        LocalDateTime createdAt
) {}
