package com.a103.backend.store.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExchangeHistoryItem(
        Integer transactionId,
        BigDecimal tokenAmount,
        String period,
        LocalDateTime createdAt
) {}
