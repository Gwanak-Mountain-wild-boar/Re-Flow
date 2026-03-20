package com.a103.backend.batch.step.processor;

import com.a103.backend.batch.dto.DistributionResult;
import com.a103.backend.blockchain.dto.response.CollectRegionResponse;
import com.a103.backend.blockchain.dto.response.ProcessRegionResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.region.entity.Region;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DistributionProcessor implements ItemProcessor<Region, DistributionResult> {

    private final BlockchainManagerService blockchainManagerService;
    private final UserRepository userRepository;

    private static final int CHUNK_SIZE = 100;

    @Override
    public DistributionResult process(Region region) throws Exception {
        CollectRegionResponse collectResponse = blockchainManagerService
                .collectRegionFunds(region.getRegionId());

        if ("CARRIED_OVER".equals(collectResponse.getStatus())) {
            String period = YearMonth.now().minusMonths(1)
                    .format(DateTimeFormatter.ofPattern("yyyyMM"));

            Transaction carryoverTx = Transaction.builder()
                    .senderId(region.getRegionId())
                    .receiverId(region.getRegionId())
                    .transactionType(Transaction.TransactionType.CARRYOVER)
                    .tokenAmount(BigDecimal.valueOf(collectResponse.getAmount()))
                    .period(period)
                    .idempotencyKey(UUID.randomUUID().toString())
                    .build();

            return new DistributionResult(List.of(carryoverTx));
        }

        long lockedAmount = collectResponse.getAmount();
        if (lockedAmount <= 0) return null;

        List<String> walletAddresses = userRepository
                .findBeneficiaryWalletAddressesByRegionId(region.getRegionId());

        if (walletAddresses.isEmpty()) return null;

        long amountPerPerson = lockedAmount / walletAddresses.size();

        for (int i = 0; i < walletAddresses.size(); i += CHUNK_SIZE) {
            List<String> chunk = walletAddresses.subList(i,
                    Math.min(i + CHUNK_SIZE, walletAddresses.size()));
            blockchainManagerService.distributeChunk(
                    region.getRegionId(),
                    chunk,
                    BigInteger.valueOf(amountPerPerson)
            );
        }

        ProcessRegionResponse finalizeResponse = blockchainManagerService
                .finalizeDistribution(region.getRegionId());

        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        // 수혜자별 트랜잭션 생성
        List<Transaction> transactions = userRepository
                .findBeneficiaryIdsByRegionId(region.getRegionId())
                .stream()
                .map(beneficiaryId -> Transaction.builder()
                        .senderId(region.getRegionId())
                        .receiverId(beneficiaryId)
                        .transactionType(Transaction.TransactionType.DISTRIBUTION)
                        .tokenAmount(BigDecimal.valueOf(amountPerPerson))
                        .period(period)
                        .idempotencyKey(UUID.randomUUID().toString())
                        .build())
                .collect(java.util.stream.Collectors.toCollection(java.util.ArrayList::new));

        // leftoverAmount가 있으면 이월 트랜잭션 추가
        if (finalizeResponse.getEvents() != null
                && finalizeResponse.getEvents().getRegionDistributed() != null) {
            long leftoverAmount = finalizeResponse.getEvents().getRegionDistributed().getLeftoverAmount();
            if (leftoverAmount > 0) {
                transactions.add(Transaction.builder()
                        .senderId(region.getRegionId())
                        .receiverId(region.getRegionId())
                        .transactionType(Transaction.TransactionType.CARRYOVER)
                        .tokenAmount(BigDecimal.valueOf(leftoverAmount))
                        .period(period)
                        .idempotencyKey(UUID.randomUUID().toString())
                        .build());
            }
        }

        return new DistributionResult(transactions);
    }
}
