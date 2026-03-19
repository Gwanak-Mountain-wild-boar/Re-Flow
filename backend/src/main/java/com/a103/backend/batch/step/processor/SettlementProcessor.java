package com.a103.backend.batch.step.processor;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.transaction.entity.Transaction;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
public class SettlementProcessor implements ItemProcessor<PaymentSummary, Transaction> {

    @Override
    public Transaction process(PaymentSummary summary) {
        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        return Transaction.builder()
                .senderId(summary.storeId())
                .receiverId(null)
                .transactionType(Transaction.TransactionType.SETTLEMENT)
                .tokenAmount(summary.totalTokenAmount())
                .period(period)
                .idempotencyKey(UUID.randomUUID().toString())
                .onchainTxHash("") // 블록체인 연동 후 채울 예정
                .build();
    }
}