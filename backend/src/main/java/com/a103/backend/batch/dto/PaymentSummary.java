package com.a103.backend.batch.dto;

import java.math.BigDecimal;

public interface PaymentSummary {
    Integer getStoreId();
    BigDecimal getTotalTokenAmount();
}
