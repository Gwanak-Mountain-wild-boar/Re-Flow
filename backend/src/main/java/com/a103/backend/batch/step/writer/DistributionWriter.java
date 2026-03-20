package com.a103.backend.batch.step.writer;

import com.a103.backend.batch.dto.DistributionResult;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DistributionWriter implements ItemWriter<DistributionResult> {

    private final TransactionRepository transactionRepository;

    @Override
    public void write(Chunk<? extends DistributionResult> chunk) {
        List<Transaction> transactions = chunk.getItems().stream()
                .flatMap(result -> result.transactions().stream())
                .toList();
        transactionRepository.saveAll(transactions);
    }
}
