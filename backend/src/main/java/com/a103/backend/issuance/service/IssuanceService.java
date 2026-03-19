package com.a103.backend.issuance.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.MintTokenResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.issuance.dto.request.IssuanceRequest;
import com.a103.backend.issuance.dto.response.IssuanceResponse;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class IssuanceService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final IssuanceLockService issuanceLockService;
    private final IssuanceIdempotencyService issuanceIdempotencyService;

    /**
     * 기부자의 현금 -> 토큰 발급 요청을 처리한다.
     */
    public IssuanceResponse issueDonationToken(
            Authentication authentication,
            IssuanceRequest request,
            String idempotencyKey
    ) throws Exception {

        Integer loginUserId = extractUserId(authentication);
        validateRequest(request);

        boolean reserved = issuanceIdempotencyService.reserve(idempotencyKey);
        if (!reserved) {
            throw new BusinessException(
                    "IDEMPOTENCY_CONFLICT",
                    "이미 처리 중이거나 처리된 요청입니다.",
                    HttpStatus.CONFLICT
            );
        }

        String lockToken = issuanceLockService.acquireIssuanceLock(request.getAccountId());
        if (lockToken == null) {
            issuanceIdempotencyService.release(idempotencyKey);
            throw new BusinessException(
                    "ISSUANCE_IN_PROGRESS",
                    "현재 해당 계정의 토큰 발급이 처리 중입니다. 잠시 후 다시 시도해주세요.",
                    HttpStatus.CONFLICT
            );
        }

        try {
            User donor = userRepository.findById(request.getAccountId())
                    .orElseThrow(() -> new BusinessException(
                            "USER_NOT_FOUND",
                            "사용자를 찾을 수 없습니다.",
                            HttpStatus.NOT_FOUND
                    ));

            if (!loginUserId.equals(donor.getUserId())) {
                throw new BusinessException(
                        "FORBIDDEN_REQUEST",
                        "본인 계정으로만 토큰 발급이 가능합니다.",
                        HttpStatus.FORBIDDEN
                );
            }

            validateDonor(donor);

            Account donorAccount = accountRepository.findById(request.getAccountId())
                    .orElseThrow(() -> new BusinessException(
                            "ACCOUNT_NOT_FOUND",
                            "계정을 찾을 수 없습니다.",
                            HttpStatus.NOT_FOUND
                    ));

            validateAccount(donorAccount);

            MintTokenResponse mintResult = executeIssuanceOnChain(
                    donorAccount.getWalletAddress(),
                    request.getAmount()
            );

            Transaction savedTransaction = saveIssuanceTransaction(
                    donor.getUserId(),
                    BigDecimal.valueOf(request.getAmount())
                            .divide(BigDecimal.valueOf(1000), 3, RoundingMode.DOWN),
                    request.getPeriod(),
                    mintResult.getTransactionHash(),
                    idempotencyKey
            );

            issuanceIdempotencyService.markCompleted(idempotencyKey);

            return IssuanceResponse.builder()
                    .transactionId(savedTransaction.getTransactionId())
                    .transactionType(savedTransaction.getTransactionType().name())
                    .fromOwnerId(savedTransaction.getSenderId())
                    .toOwnerId(savedTransaction.getReceiverId())
                    .walletAddress(donorAccount.getWalletAddress())
                    .tokenAmount(savedTransaction.getTokenAmount())
                    .period(savedTransaction.getPeriod())
                    .txHash(savedTransaction.getOnchainTxHash())
                    .message("Donation token purchase completed successfully")
                    .build();

        } catch (Exception e) {
            issuanceIdempotencyService.release(idempotencyKey);
            throw e;
        } finally {
            issuanceLockService.releaseIssuanceLock(request.getAccountId(), lockToken);
        }
    }

    private Integer extractUserId(Authentication authentication) {
//        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
//        return principal.getUserId();
//        return Integer.valueOf(authentication.getName());
        return 1001; // 테스트용 임시
    }

    private void validateRequest(IssuanceRequest request) {
        if (request.getAccountId() == null) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "accountId is required",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getAmount() == null || request.getAmount() <= 0) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "amount must be greater than 0",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getPeriod() == null || !request.getPeriod().matches("^\\d{6}$")) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "period must be in yyyymm format",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validateDonor(User donor) {
        if (donor.getRoleType() != User.RoleType.DONOR) {
            throw new BusinessException(
                    "INVALID_USER_ROLE",
                    "기부자 계정만 토큰 발급이 가능합니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private void validateAccount(Account account) {
        if (account.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "ACCOUNT_INACTIVE",
                    "비활성 계정입니다.",
                    HttpStatus.FORBIDDEN
            );
        }

        if (account.getWalletAddress() == null || account.getWalletAddress().isBlank()) {
            throw new BusinessException(
                    "WALLET_NOT_FOUND",
                    "Wallet does not exist for the given ownerId",
                    HttpStatus.NOT_FOUND
            );
        }
    }

    private MintTokenResponse executeIssuanceOnChain(String donorWalletAddress, Long amount) {
        try {
            return blockchainManagerService.buyDonationToken(
                    donorWalletAddress,
                    BigInteger.valueOf(amount)
            );
        } catch (Exception e) {
            log.error("블록체인 토큰 발급 실패 - walletAddress={}, amount={}", donorWalletAddress, amount, e);
            throw new BusinessException(
                    "BLOCKCHAIN_TX_FAILED",
                    "Failed to execute buyDonationToken on blockchain network",
                    HttpStatus.BAD_GATEWAY
            );
        }
    }

    private Transaction saveIssuanceTransaction(
            Integer receiverUserId,
            BigDecimal amount,
            String period,
            String txHash,
            String idempotencyKey
    ) {
        try {
            Transaction transaction = Transaction.builder()
                    .senderId(null)
                    .receiverId(receiverUserId)
                    .transactionType(Transaction.TransactionType.ISSUANCE)
                    .tokenAmount(amount)
                    .period(period)
                    .onchainTxHash(txHash)
                    .idempotencyKey(idempotencyKey)
                    .createdAt(LocalDateTime.now())
                    .build();

            log.info("receiverUserId={}", receiverUserId);
            log.info("getSenderId={}", transaction.getSenderId());

            return transactionRepository.save(transaction);
        } catch (Exception e) {
            log.error("토큰 발급 거래 저장 실패 - receiverUserId={}, amount={}", receiverUserId, amount, e);
            throw new BusinessException(
                    "ISSUANCE_DB_SAVE_FAILED",
                    "토큰 발급 거래 저장 중 오류가 발생했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }
}