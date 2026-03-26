package com.a103.backend.donation.service;

import com.a103.backend.common.security.JwtTokenProvider;
import com.a103.backend.donation.dto.response.DonationDetailResponse;
import com.a103.backend.donation.dto.response.DonationHistoryItem;
import com.a103.backend.donation.dto.response.DonationHistoryResponse;
import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DonationHistoryService {

    private final TransactionRepository transactionRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final RegionRepository regionRepository;

    public DonationHistoryResponse getDonationHistories(String authorizationHeader, int page, int size) {
        if (page < 0 || size < 0) {
            throw DonationHistoryException.invalidPageRequest();
        }

        String token = extractToken(authorizationHeader);
        validateToken(token);
        Integer userId = jwtTokenProvider.getUserId(token);

        Page<Transaction> donationPage = transactionRepository.findBySenderIdAndTransactionType(
                userId,
                Transaction.TransactionType.DONATION,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );

        List<DonationHistoryItem> items = donationPage.getContent().stream()
                .map(this::toItem)
                .toList();

        return new DonationHistoryResponse(
                donationPage.getNumber(),
                donationPage.getSize(),
                donationPage.getTotalElements(),
                items
        );
    }

    public DonationDetailResponse getDonationDetail(String authorizationHeader, Integer donationId) {
        if (donationId == null || donationId < 1) {
            throw DonationHistoryException.invalidDonationId();
        }

        String token = extractToken(authorizationHeader);
        validateToken(token);
        Integer userId = jwtTokenProvider.getUserId(token);

        Transaction transaction = transactionRepository.findByTransactionIdAndTransactionTypeAndSenderId(
                        donationId,
                        Transaction.TransactionType.DONATION,
                        userId
                )
                .orElseThrow(DonationHistoryException::donationNotFound);

        Integer regionCode = transaction.getReceiverId();
        String regionName = resolveRegionName(regionCode);

        return new DonationDetailResponse(
                transaction.getTransactionId(),
                regionCode,
                regionName,
                transaction.getTokenAmount().longValue(),
                "COMPLETED",
                transaction.getCreatedAt()
        );
    }

    private DonationHistoryItem toItem(Transaction transaction) {
        Integer regionCode = transaction.getReceiverId();
        String regionName = resolveRegionName(regionCode);

        return new DonationHistoryItem(
                transaction.getTransactionId(),
                regionCode,
                regionName,
                transaction.getTokenAmount().longValue(),
                "COMPLETED",
                transaction.getCreatedAt()
        );
    }

    private String resolveRegionName(Integer regionCode) {
        if (regionCode == null) {
            return null;
        }

        Region region = regionRepository.findById(regionCode)
                .orElseThrow(DonationHistoryException::donationNotFound);

        return region.getSido() + " " + region.getSigungu();
    }

    private String extractToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw DonationHistoryException.invalidAuthorizationHeader();
        }

        String token = authorizationHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw DonationHistoryException.invalidAuthorizationHeader();
        }

        return token;
    }

    private void validateToken(String token) {
        if (!jwtTokenProvider.validateToken(token)) {
            throw DonationHistoryException.invalidAccessToken();
        }
    }
}