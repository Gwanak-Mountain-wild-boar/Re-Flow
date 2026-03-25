package com.a103.backend.refund.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.BlockchainTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.common.security.CurrentUserProvider;
import com.a103.backend.common.util.TokenUnitConverter;
import com.a103.backend.refund.dto.request.RefundRequest;
import com.a103.backend.refund.dto.response.RefundResponse;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class RefundService {

    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final RefundLockService refundLockService;
    private final CurrentUserProvider currentUserProvider;
    private final PasswordEncoder passwordEncoder;

    public RefundResponse refund(
            String authorizationHeader,
            RefundRequest request,
            String idempotencyKey
    ) throws Exception {

        Integer donorId = currentUserProvider.getCurrentUserId(authorizationHeader);

        validateIdempotency(idempotencyKey);
        validateRefundRequest(request);

        User donor = userRepository.findById(donorId)
                .orElseThrow(() -> new BusinessException(
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        Account donorAccount = accountRepository.findById(donorId)
                .orElseThrow(() -> new BusinessException(
                        "ACCOUNT_NOT_FOUND",
                        "계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        validatePin(donor, request.getPinCode());
        validateAccountStatus(donorAccount);

        String lockToken = refundLockService.acquireRefundLock(donorId);
        if (lockToken == null) {
            throw new BusinessException(
                    "REFUND_IN_PROGRESS",
                    "현재 해당 기부자의 환불이 처리 중입니다. 잠시 후 다시 시도해주세요.",
                    HttpStatus.CONFLICT
            );
        }

        try {
            BigDecimal refundTokenAmount = normalizeTokenAmount(request.getRefundTokenAmount());

            BigInteger onChainBalance = blockchainManagerService.getDonorBalance(
                    donorAccount.getWalletAddress()
            );

            validateSufficientBalance(onChainBalance, refundTokenAmount);

            BlockchainTxResponse txResult = executeOnChainRefund(
                    donorAccount,
                    refundTokenAmount
            );

            Transaction refundTransaction = saveRefundTransaction(
                    donorId,
                    refundTokenAmount,
                    txResult.getTransactionHash(),
                    idempotencyKey
            );

            return RefundResponse.builder()
                    .transactionId(refundTransaction.getTransactionId())
                    .onchainTxHash(refundTransaction.getOnchainTxHash())
                    .refundTokenAmount(refundTransaction.getTokenAmount())
                    .refundCashAmount(TokenUnitConverter.displayTokenToCash(refundTransaction.getTokenAmount()))
                    .period(refundTransaction.getPeriod())
                    .senderId(refundTransaction.getSenderId())
                    .receiverId(refundTransaction.getReceiverId())
                    .transactionType(refundTransaction.getTransactionType().name())
                    .build();

        } finally {
            refundLockService.releaseRefundLock(donorId, lockToken);
        }
    }

    private void validateIdempotency(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessException(
                    "INVALID_IDEMPOTENCY_KEY",
                    "Idempotency-Key 헤더가 필요합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            throw new BusinessException(
                    "DUPLICATE_REQUEST",
                    "이미 처리된 요청입니다.",
                    HttpStatus.CONFLICT
            );
        }
    }

    private void validateRefundRequest(RefundRequest request) {
        if (request == null) {
            throw new BusinessException(
                    "INVALID_REQUEST",
                    "환불 요청 정보가 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getRefundTokenAmount() == null) {
            throw new BusinessException(
                    "INVALID_REFUND_AMOUNT",
                    "환불 토큰 수량이 필요합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (request.getPinCode() == null || request.getPinCode().isBlank()) {
            throw new BusinessException(
                    "INVALID_PIN_CODE",
                    "핀번호가 필요합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validatePin(User donor, String pinCode) {
        if (donor.getPinCodeHash() == null || !passwordEncoder.matches(pinCode, donor.getPinCodeHash())) {
            throw new BusinessException(
                    "INVALID_PIN_CODE",
                    "핀번호가 일치하지 않습니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    private void validateAccountStatus(Account donorAccount) {
        if (donorAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "ACCOUNT_INACTIVE",
                    "계정이 비활성 상태입니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private BigDecimal normalizeTokenAmount(BigDecimal tokenAmount) {
        if (tokenAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "환불 토큰 수량은 0보다 커야 합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (tokenAmount.scale() > 3) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "환불 토큰 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return tokenAmount.setScale(3, java.math.RoundingMode.DOWN);
    }

    private void validateSufficientBalance(BigInteger onChainBalance, BigDecimal refundTokenAmount) {
        BigInteger requestedRaw = TokenUnitConverter.displayTokenToRaw(refundTokenAmount);

        if (onChainBalance.compareTo(BigInteger.ZERO) <= 0) {
            throw new BusinessException(
                    "INSUFFICIENT_TOKEN_BALANCE",
                    "환불 가능한 토큰 잔액이 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (onChainBalance.compareTo(requestedRaw) < 0) {
            throw new BusinessException(
                    "INSUFFICIENT_TOKEN_BALANCE",
                    "보유 토큰이 부족하여 환불할 수 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private BlockchainTxResponse executeOnChainRefund(
            Account donorAccount,
            BigDecimal refundTokenAmount
    ) throws Exception {

        BigInteger rawAmount = TokenUnitConverter.displayTokenToRaw(refundTokenAmount);

        BlockchainTxResponse response = blockchainManagerService.refundDonorToken(
                donorAccount.getWalletAddress(),
                rawAmount
        );

        if (response == null || !response.isStatus()) {
            throw new BusinessException(
                    "BLOCKCHAIN_REFUND_FAILED",
                    "블록체인 환불 처리에 실패했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        if (response.getTransactionHash() == null || response.getTransactionHash().isBlank()) {
            throw new BusinessException(
                    "BLOCKCHAIN_TX_HASH_MISSING",
                    "블록체인 환불 트랜잭션 해시가 없습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }

        return response;
    }

    private Transaction saveRefundTransaction(
            Integer donorId,
            BigDecimal refundTokenAmount,
            String txHash,
            String idempotencyKey
    ) {
        Transaction refundTransaction = Transaction.builder()
                .senderId(donorId)
                .receiverId(null)
                .transactionType(Transaction.TransactionType.REFUND)
                .tokenAmount(refundTokenAmount)
                .period(currentPeriod())
                .onchainTxHash(txHash)
                .idempotencyKey(idempotencyKey)
                .build();

        return transactionRepository.save(refundTransaction);
    }

    private String currentPeriod() {
        return YearMonth.now(KOREA_ZONE).format(PERIOD_FORMATTER);
    }
}