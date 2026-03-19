package com.a103.backend.batch.step.reader;

import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SettlementReader {
    private final TransactionRepository transactionRepository;

    public ItemReader<PaymentSummary> reader(String period) {
        List<PaymentSummary> summaries = transactionRepository.findPaymentSummaryByPeriod(period);
        return new ListItemReader<>(summaries);
    }
}
