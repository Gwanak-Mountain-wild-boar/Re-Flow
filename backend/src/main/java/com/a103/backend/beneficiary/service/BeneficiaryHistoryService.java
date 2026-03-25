package com.a103.backend.beneficiary.service;

import com.a103.backend.beneficiary.dto.response.BeneficiaryHistoryItem;
import com.a103.backend.beneficiary.dto.response.BeneficiaryHistoryResponse;
import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BeneficiaryHistoryService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final JwtTokenProvider jwtTokenProvider;

    public BeneficiaryHistoryResponse getBeneficiaryHistories(
            String authorizationHeader,
            int page,
            int size,
            String period
    ) {
        if (page < 0 || size < 0) {
            throw BeneficiaryHistoryException.invalidPageRequest();
        }

        if (period != null && !period.isBlank() && !period.matches("^\\d{6}$")) {
            throw BeneficiaryHistoryException.invalidPeriod();
        }

        String token = extractToken(authorizationHeader);
        validateToken(token);
        Integer userId = jwtTokenProvider.getUserId(token);

        Page<Transaction> historyPage = transactionRepository.findHistoryBySenderIdAndTypeAndPeriod(
                userId,
                Transaction.TransactionType.PAYMENT,
                normalizePeriod(period),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        Map<Integer, String> storeNames = userRepository.findAllById(
                        historyPage.getContent().stream()
                                .map(Transaction::getReceiverId)
                                .distinct()
                                .toList()
                ).stream()
                .collect(java.util.stream.Collectors.toMap(User::getUserId, User::getName));

        List<BeneficiaryHistoryItem> items = historyPage.getContent().stream()
                .map(transaction -> new BeneficiaryHistoryItem(
                        transaction.getTransactionId(),
                        storeNames.getOrDefault(transaction.getReceiverId(), ""),
                        toCashAmount(transaction.getTokenAmount()),
                        transaction.getCreatedAt()
                ))
                .toList();

        return new BeneficiaryHistoryResponse(
                historyPage.getNumber(),
                historyPage.getSize(),
                historyPage.getTotalElements(),
                items
        );
    }

    private Long toCashAmount(BigDecimal tokenAmount) {
        return tokenAmount.multiply(BigDecimal.valueOf(1000)).longValue();
    }

    private String normalizePeriod(String period) {
        if (period == null || period.isBlank()) {
            return null;
        }
        return period;
    }

    private String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw BeneficiaryHistoryException.invalidAuthorizationHeader();
        }

        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw BeneficiaryHistoryException.invalidAuthorizationHeader();
        }

        return token;
    }

    private void validateToken(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw BeneficiaryHistoryException.invalidAccessToken();
        }
    }
}
