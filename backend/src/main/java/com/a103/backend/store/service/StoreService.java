package com.a103.backend.store.service;

import com.a103.backend.auth.service.AuthException;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.store.dto.ExchangeHistoryItem;
import com.a103.backend.store.dto.PagedResponse;
import com.a103.backend.store.dto.PaymentHistoryItem;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class StoreService {

    private final JwtTokenProvider jwtTokenProvider;
    private final TransactionRepository transactionRepository;

    private Integer extractUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw AuthException.invalidAuthorizationHeader();
        }
        String token = authorization.substring(7).trim();
        if (!jwtTokenProvider.validateToken(token)) {
            throw AuthException.invalidAccessToken();
        }
        return jwtTokenProvider.getUserId(token);
    }

    public PagedResponse<PaymentHistoryItem> getPaymentHistory(String authorization, int page, int size) {
        Integer storeUserId = extractUserId(authorization);
        Page<Transaction> txPage = transactionRepository.findByReceiverIdAndTransactionType(
                storeUserId,
                Transaction.TransactionType.PAYMENT,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<PaymentHistoryItem> items = txPage.getContent().stream()
                .map(tx -> new PaymentHistoryItem(
                        tx.getTransactionId(),
                        tx.getSenderId(),
                        tx.getTokenAmount(),
                        tx.getCreatedAt()
                ))
                .toList();
        return new PagedResponse<>(
                txPage.getNumber(),
                txPage.getSize(),
                txPage.getTotalElements(),
                items
        );
    }

    public PagedResponse<ExchangeHistoryItem> getExchangeHistory(String authorization, int page, int size) {
        Integer storeUserId = extractUserId(authorization);
        Page<Transaction> txPage = transactionRepository.findBySenderIdAndTransactionType(
                storeUserId,
                Transaction.TransactionType.SETTLEMENT,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<ExchangeHistoryItem> items = txPage.getContent().stream()
                .map(tx -> new ExchangeHistoryItem(
                        tx.getTransactionId(),
                        tx.getTokenAmount(),
                        tx.getPeriod(),
                        tx.getCreatedAt()
                ))
                .toList();
        return new PagedResponse<>(
                txPage.getNumber(),
                txPage.getSize(),
                txPage.getTotalElements(),
                items
        );
    }
}
