package com.a103.backend.refund.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.BlockchainTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.refund.dto.request.RefundRequest;
import com.a103.backend.refund.dto.response.RefundResponse;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Transactional
public class RefundService {

    private static final BigDecimal CASH_PER_TOKEN = BigDecimal.valueOf(1000);
    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final RefundLockService refundLockService;

    /**
     * 토큰 수량 기반 환불
     *
     * 1. 사용자 인증 / PIN 검증
     * 2. 동일 기부자 환불 락 획득
     * 3. 온체인 현재 잔액 조회
     * 4. 요청 토큰 수량 이상인지 검증
     * 5. 요청 수량만큼 온체인 소각
     * 6. REFUND 거래 저장
     * 7. 환불 현금 금액 계산 후 응답
     */
    public RefundResponse refund(
            Authentication authentication,
            RefundRequest request,
            String idempotencyKey
    ) throws Exception {

//        Integer donorId = extractUserId(authentication);
        Integer donorId = 10001;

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
                    .refundCashAmount(tokenToCash(refundTransaction.getTokenAmount()))
                    .period(refundTransaction.getPeriod())
                    .senderId(refundTransaction.getSenderId())
                    .receiverId(refundTransaction.getReceiverId())
                    .transactionType(refundTransaction.getTransactionType().name())
                    .build();

        } finally {
            refundLockService.releaseRefundLock(donorId, lockToken);
        }
    }

    /**
     * 현재 인증 구조를 몰라서 가장 안전하게 authentication.getName()을 숫자 userId로 사용하는 방식으로 작성.
     * 만약 getName()이 username/email을 반환하는 구조면 여기를 네 principal 구조에 맞게 바꿔야 한다.
     */
    private Integer extractUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(
                    "UNAUTHORIZED",
                    "인증 정보가 없습니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }

        try {
            return Integer.valueOf(authentication.getName());
        } catch (NumberFormatException e) {
            throw new BusinessException(
                    "INVALID_AUTH_PRINCIPAL",
                    "인증 사용자 식별값이 올바르지 않습니다.",
                    HttpStatus.UNAUTHORIZED
            );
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
        if (donor.getPinCodeHash() == null || !donor.getPinCodeHash().equals(pinCode)) {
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

    /**
     * 현재 컨트랙트 호출은 Uint256 기반이므로 정수 토큰만 허용한다.
     */
    private BigDecimal normalizeTokenAmount(BigDecimal tokenAmount) {
        if (tokenAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "환불 토큰 수량은 0보다 커야 합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        try {
            tokenAmount.toBigIntegerExact();
        } catch (ArithmeticException e) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "현재 환불은 정수 토큰 단위만 가능합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return tokenAmount;
    }

    private void validateSufficientBalance(BigInteger onChainBalance, BigDecimal refundTokenAmount) {
        BigInteger requestedAmount = toBlockchainTokenAmount(refundTokenAmount);

        if (onChainBalance.compareTo(BigInteger.ZERO) <= 0) {
            throw new BusinessException(
                    "INSUFFICIENT_TOKEN_BALANCE",
                    "환불 가능한 토큰 잔액이 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (onChainBalance.compareTo(requestedAmount) < 0) {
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

        BigInteger blockchainAmount = toBlockchainTokenAmount(refundTokenAmount);

        BlockchainTxResponse response = blockchainManagerService.refundDonorToken(
                donorAccount.getWalletAddress(),
                blockchainAmount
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

    private BigInteger toBlockchainTokenAmount(BigDecimal tokenAmount) {
        try {
            return tokenAmount.toBigIntegerExact();
        } catch (ArithmeticException e) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "환불 가능한 토큰 수량이 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private Long tokenToCash(BigDecimal tokenAmount) {
        return tokenAmount.multiply(CASH_PER_TOKEN).longValueExact();
    }

    private String currentPeriod() {
        return YearMonth.now(KOREA_ZONE).format(PERIOD_FORMATTER);
    }
}