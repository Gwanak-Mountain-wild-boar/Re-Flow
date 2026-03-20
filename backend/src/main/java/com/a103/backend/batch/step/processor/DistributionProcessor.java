package com.a103.backend.batch.step.processor;

import com.a103.backend.blockchain.dto.response.CollectRegionResponse;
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
public class DistributionProcessor implements ItemProcessor<Region, Transaction> {

    private final BlockchainManagerService blockchainManagerService;
    private final UserRepository userRepository;

    private static final int CHUNK_SIZE = 100;

    @Override
    public Transaction process(Region region) throws Exception {
        // 1단계: 지역 자금 수집 및 잠금
        CollectRegionResponse collectResponse = blockchainManagerService
                .collectRegionFunds(region.getRegionId());

        // CARRIED_OVER면 skip
        if ("CARRIED_OVER".equals(collectResponse.getStatus())) {
            log.info("지역 이월 처리 - regionId: {}", region.getRegionId());
            return null;
        }

        long lockedAmount = collectResponse.getAmount();
        if (lockedAmount <= 0) return null;

        // 2단계: 수혜자 목록 조회
        List<String> walletAddresses = userRepository
                .findBeneficiaryWalletAddressesByRegionId(region.getRegionId());

        if (walletAddresses.isEmpty()) return null;

        // 1인당 분배량 계산 (소수점 3자리 이하 버림 → BIGINT 기준 1000 나누기)
        long amountPerPerson = lockedAmount / walletAddresses.size();

        // 3단계: 청크 단위로 분배
        for (int i = 0; i < walletAddresses.size(); i += CHUNK_SIZE) {
            List<String> chunk = walletAddresses.subList(i,
                    Math.min(i + CHUNK_SIZE, walletAddresses.size()));
            blockchainManagerService.distributeChunk(
                    region.getRegionId(),
                    chunk,
                    BigInteger.valueOf(amountPerPerson)
            );
        }

        // 4단계: 분배 완료 처리
        blockchainManagerService.finalizeDistribution(region.getRegionId());

        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        return Transaction.builder()
                .senderId(region.getRegionId())
                .receiverId(null)
                .transactionType(Transaction.TransactionType.DISTRIBUTION)
                .tokenAmount(BigDecimal.valueOf(amountPerPerson * walletAddresses.size()))
                .period(period)
                .idempotencyKey(UUID.randomUUID().toString())
                .build();
    }
}
