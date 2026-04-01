package com.a103.backend.batch.dto;

import com.a103.backend.transaction.entity.Transaction;

import java.util.List;

public record DistributionResult(
        List<Transaction> transactions
) {
}
