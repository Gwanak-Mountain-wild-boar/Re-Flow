package com.a103.backend.batch.step.processor;

import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.batch.dto.PaymentSummary;
import com.a103.backend.blockchain.dto.response.RequestSettlementResponse;
import com.a103.backend.blockchain.dto.response.SettlementTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.transaction.entity.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class SettlementProcessor implements ItemProcessor<PaymentSummary, Transaction> {

    private final BlockchainManagerService blockchainManagerService;
    private final AccountRepository accountRepository;

    @Override
    public Transaction process(PaymentSummary summary) throws Exception {
        log.info("정산 처리 시작 - storeId: {}, totalTokenAmount: {}",
                summary.getStoreId(), summary.getTotalTokenAmount());
        // 가맹점 지갑 주소 조회
        String merchantAddress = accountRepository.findWalletAddressById(summary.getStoreId());

        // 1단계: 정산 요청
        RequestSettlementResponse requestResponse = blockchainManagerService
                .requestSettlement(merchantAddress, BigInteger.valueOf(summary.getTotalTokenAmount().longValue()));

        // 2단계: 정산 승인
        blockchainManagerService.approveSettlement(requestResponse.getSettlementId());

        // 3단계: 토큰 소각
        SettlementTxResponse payResponse = blockchainManagerService
                .paySettlement(requestResponse.getSettlementId());

        String period = YearMonth.now().minusMonths(1)
                .format(DateTimeFormatter.ofPattern("yyyyMM"));

        return Transaction.builder()
                .senderId(summary.getStoreId())
                .receiverId(null)
                .transactionType(Transaction.TransactionType.SETTLEMENT)
                .tokenAmount(summary.getTotalTokenAmount())
                .period(period)
                .idempotencyKey(UUID.randomUUID().toString())
                .onchainTxHash(payResponse.getTransactionHash())
                .build();
    }
}
