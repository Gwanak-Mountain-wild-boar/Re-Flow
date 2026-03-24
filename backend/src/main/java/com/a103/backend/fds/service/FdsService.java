package com.a103.backend.fds.service;

import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.fds.dto.request.FdsAnalyzeRequest;
import com.a103.backend.fds.dto.response.FdsAnalyzeResponse;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FdsService {
    private final RestTemplate restTemplate;
    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    @Value("${fds.api.url}")
    private String fdsApiUrl;

    public FdsAnalyzeResponse analyze(String period) {
        log.info("FDS 분석 요청 - period: {}", period);
        FdsAnalyzeRequest request = new FdsAnalyzeRequest(period);
        FdsAnalyzeResponse response = restTemplate.postForObject(
                fdsApiUrl + "/fds/batch/analyze",
                request,
                FdsAnalyzeResponse.class
        );
        log.info("FDS 분석 완료 - period: {}, analyzedCount: {}", period, response.analyzedCount());

        // BLOCK 판정된 계정 블랙리스트 처리
        List<Long> blockedTransactionIds = response.results()
                .stream()
                .filter(result -> "BLOCK".equals(result.action()))
                .map(FdsAnalyzeResponse.FdsResult::transactionId)
                .toList();

        for (Long transactionId : blockedTransactionIds) {
            transactionRepository.findById(transactionId.intValue())
                    .map(Transaction::getSenderId)
                    .flatMap(accountRepository::findById)
                    .ifPresent(account -> {
                        account.blacklist();
                        accountRepository.save(account);
                        log.info("계정 블랙리스트 처리 - accountId: {}", account.getAccountId());
                    });
        }

        return response;
    }
}
