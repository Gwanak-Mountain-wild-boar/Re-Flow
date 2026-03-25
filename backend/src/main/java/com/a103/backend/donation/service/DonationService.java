package com.a103.backend.donation.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.request.DonateRequest;
import com.a103.backend.blockchain.dto.response.DonateTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.common.util.AfterCommitExecutor;
import com.a103.backend.common.util.TokenUnitConverter;
import com.a103.backend.statistic.service.StatisticsRedisService;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DonationService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final DonationLockService donationLockService;
    private final StatisticsRedisService statisticsRedisService;

    public DonateTxResponse donate(
            Authentication authentication,
            DonateRequest request,
            String idempotencyKey
    ) throws Exception {

        Integer donorId = extractUserId(authentication);

        validateIdempotency(idempotencyKey);

        User donor = userRepository.findById(donorId)
                .orElseThrow(() -> new BusinessException(
                        "USER_NOT_FOUND",
                        "기부자를 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        Account donorAccount = accountRepository.findById(donorId)
                .orElseThrow(() -> new BusinessException(
                        "ACCOUNT_NOT_FOUND",
                        "기부자 계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        Integer regionId = Math.toIntExact(request.getRegionId());

        Account regionAccount = accountRepository.findById(regionId)
                .orElseThrow(() -> new BusinessException(
                        "REGION_ACCOUNT_NOT_FOUND",
                        "지역 계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        validateDonorRole(donor);
        validateAccountStatus(donorAccount, regionAccount);
        validateDonorWalletMatch(request.getDonor(), donorAccount.getWalletAddress());

        // 요청 amount 는 이제 "표시 토큰 문자열"로 해석
        BigDecimal donationTokenAmount = parseDisplayTokenAmount(request.getAmount());
        validateDonationAmount(donationTokenAmount);

        String lockToken = donationLockService.acquireDonationLock(donorId);
        if (lockToken == null) {
            throw new BusinessException(
                    "DONATION_IN_PROGRESS",
                    "현재 해당 기부자의 기부가 처리 중입니다. 잠시 후 다시 시도해주세요.",
                    HttpStatus.CONFLICT
            );
        }

        try {
            validateOnChainBalance(donorAccount.getWalletAddress(), donationTokenAmount);

            DonateTxResponse txResult = executeOnChainDonation(
                    donorAccount.getWalletAddress(),
                    request.getRegionId(),
                    donationTokenAmount
            );

            Transaction savedTransaction;
            try {
                savedTransaction = saveDonationTransaction(
                        donorId,
                        regionId,
                        donationTokenAmount,
                        txResult.getTransactionHash(),
                        idempotencyKey
                );
            } catch (Exception e) {
                log.error(
                        "CRITICAL - 온체인 기부 성공 후 DB 저장 실패. donorId={}, donorWallet={}, regionId={}, amount={}, txHash={}, idempotencyKey={}",
                        donorId,
                        donorAccount.getWalletAddress(),
                        regionId,
                        donationTokenAmount,
                        txResult.getTransactionHash(),
                        idempotencyKey,
                        e
                );

                throw new BusinessException(
                        "DONATION_DB_SAVE_FAILED_AFTER_ONCHAIN_SUCCESS",
                        "블록체인 기부는 성공했지만 내부 저장에 실패했습니다. 관리자 확인이 필요합니다.",
                        HttpStatus.INTERNAL_SERVER_ERROR
                );
            }

            AfterCommitExecutor.run(() ->
                    // 주의: 이 부분은 StatisticsRedisService가 long 기준이면 소수점 손실 가능
                    statisticsRedisService.increaseDonation(
                            regionId,
                            savedTransaction.getTokenAmount().longValue()
                    )
            );

            // 현재 Controller / DTO 구조 유지
            return txResult;

        } finally {
            donationLockService.releaseDonationLock(donorId, lockToken);
        }
    }

    private Integer extractUserId(Authentication authentication) {
//        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
//        return principal.getUserId();
        return 10001;
    }

    private void validateIdempotency(String idempotencyKey) {
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            throw new BusinessException(
                    "DUPLICATE_REQUEST",
                    "이미 처리된 요청입니다.",
                    HttpStatus.CONFLICT
            );
        }
    }

    private void validateDonorRole(User donor) {
        if (donor.getRoleType() == null || !"DONOR".equals(donor.getRoleType().name())) {
            throw new BusinessException(
                    "INVALID_DONOR_ROLE",
                    "기부자 계정만 기부할 수 있습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateAccountStatus(Account donorAccount, Account regionAccount) {
        if (donorAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "DONOR_ACCOUNT_INACTIVE",
                    "기부자 계정이 비활성 상태입니다.",
                    HttpStatus.FORBIDDEN
            );
        }

        if (regionAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "REGION_ACCOUNT_INACTIVE",
                    "지역 계정이 비활성 상태입니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private void validateDonorWalletMatch(String requestDonorWallet, String actualDonorWallet) {
        if (requestDonorWallet == null || requestDonorWallet.isBlank()) {
            throw new BusinessException(
                    "DONOR_WALLET_REQUIRED",
                    "기부자 지갑 주소가 필요합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (!actualDonorWallet.equalsIgnoreCase(requestDonorWallet)) {
            throw new BusinessException(
                    "DONOR_WALLET_MISMATCH",
                    "요청한 기부자 지갑 주소가 로그인한 계정과 일치하지 않습니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    /**
     * request.amount 문자열을 "표시 토큰 수량"으로 파싱
     * 예: "10.000"
     */
    private BigDecimal parseDisplayTokenAmount(String amount) {
        try {
            return new BigDecimal(amount);
        } catch (Exception e) {
            throw new BusinessException(
                    "INVALID_DONATION_AMOUNT",
                    "기부 수량이 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    /**
     * 표시 토큰 검증
     * - 0보다 커야 함
     * - 소수점 셋째 자리까지만 허용
     */
    private void validateDonationAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_DONATION_AMOUNT",
                    "기부 수량은 0보다 커야 합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (amount.scale() > 3) {
            throw new BusinessException(
                    "INVALID_DONATION_AMOUNT",
                    "기부 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateOnChainBalance(String donorWalletAddress, BigDecimal donationTokenAmount) throws Exception {
        BigInteger currentBalance = blockchainManagerService.getDonorBalance(donorWalletAddress);
        BigInteger requestedRaw = TokenUnitConverter.displayTokenToRaw(
                donationTokenAmount.setScale(3, RoundingMode.DOWN)
        );

        if (currentBalance == null) {
            throw new BusinessException(
                    "BALANCE_CHECK_FAILED",
                    "기부자 잔액을 확인할 수 없습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        if (currentBalance.compareTo(requestedRaw) < 0) {
            throw new BusinessException(
                    "INSUFFICIENT_BALANCE",
                    "잔액이 부족합니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    private DonateTxResponse executeOnChainDonation(
            String donorWalletAddress,
            long regionId,
            BigDecimal amount
    ) throws Exception {

        BigInteger rawAmount = TokenUnitConverter.displayTokenToRaw(
                amount.setScale(3, RoundingMode.DOWN)
        );

        DonateTxResponse response = blockchainManagerService.donateToRegion(
                donorWalletAddress,
                regionId,
                rawAmount
        );

        if (response == null || !response.isStatus()) {
            throw new BusinessException(
                    "BLOCKCHAIN_DONATION_FAILED",
                    "블록체인 기부 처리에 실패했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        if (response.getTransactionHash() == null || response.getTransactionHash().isBlank()) {
            throw new BusinessException(
                    "BLOCKCHAIN_TX_HASH_MISSING",
                    "블록체인 기부 트랜잭션 해시가 없습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        return response;
    }

    private Transaction saveDonationTransaction(
            Integer donorId,
            Integer regionId,
            BigDecimal amount,
            String txHash,
            String idempotencyKey
    ) {
        Transaction transaction = Transaction.builder()
                .senderId(donorId)
                .receiverId(regionId)
                .transactionType(Transaction.TransactionType.DONATION)
                .tokenAmount(amount.setScale(3, RoundingMode.DOWN))
                .period(currentPeriod())
                .onchainTxHash(txHash)
                .idempotencyKey(idempotencyKey)
                .build();

        return transactionRepository.save(transaction);
    }

    private String currentPeriod() {
        return YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
    }
}