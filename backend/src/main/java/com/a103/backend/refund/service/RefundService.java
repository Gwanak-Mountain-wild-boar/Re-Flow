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

@Service
@RequiredArgsConstructor
@Transactional
public class RefundService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final BlockchainManagerService blockchainManagerService;
    private final RefundLockService chargeRefundLockService;

    /**
     * CHARGE 환불
     *
     * CHARGE:
     * - sender_id   = 시스템 account_id
     * - receiver_id = 기부자
     *
     * REFUND:
     * - sender_id   = 기부자
     * - receiver_id = 시스템 account_id
     */
    public RefundResponse refundCharge(
            Authentication authentication,
            RefundRequest request,
            String idempotencyKey
    ) throws Exception {

        Integer donorId = extractUserId(authentication);

        validateIdempotency(idempotencyKey);

        Transaction originalCharge = transactionRepository
                .findByTransactionIdAndTransactionType(
                        request.getChargeTransactionId(),
                        Transaction.TransactionType.CHARGE
                )
                .orElseThrow(() -> new BusinessException(
                        "CHARGE_NOT_FOUND",
                        "환불할 충전 거래를 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        validateChargeOwner(originalCharge, donorId);
        validateAlreadyRefunded(originalCharge);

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

        String lockToken = chargeRefundLockService.acquireRefundLock(donorId);
        if (lockToken == null) {
            throw new BusinessException(
                    "REFUND_IN_PROGRESS",
                    "현재 해당 기부자의 환불이 처리 중입니다. 잠시 후 다시 시도해주세요.",
                    HttpStatus.CONFLICT
            );
        }

        try {
            BlockchainTxResponse txResult = executeOnChainRefund(donorAccount, originalCharge);

            Transaction refundTransaction = saveRefundTransaction(
                    donorId,
                    originalCharge,
                    txResult.getTransactionHash(),
                    idempotencyKey
            );

            return RefundResponse.builder()
                    .transactionId(refundTransaction.getTransactionId())
                    .originalChargeTransactionId(originalCharge.getTransactionId())
                    .onchainTxHash(refundTransaction.getOnchainTxHash())
                    .refundCashAmount(tokenToCash(refundTransaction.getTokenAmount()))
                    .period(refundTransaction.getPeriod())
                    .senderId(refundTransaction.getSenderId())
                    .receiverId(refundTransaction.getReceiverId())
                    .transactionType(refundTransaction.getTransactionType().name())
                    .build();

        } finally {
            chargeRefundLockService.releaseRefundLock(donorId, lockToken);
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

    /**
     * CHARGE의 실제 발생자(receiver)가 현재 donor인지 확인
     */
    private void validateChargeOwner(Transaction originalCharge, Integer donorId) {
        if (!donorId.equals(originalCharge.getReceiverId())) {
            throw new BusinessException(
                    "REFUND_FORBIDDEN",
                    "본인의 충전 거래만 환불할 수 있습니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    /**
     * 현재 스키마에는 original_transaction_id가 없어서
     * 동일 donor(receiver) + 동일 token_amount + 동일 period에 대해
     * sender/receiver가 뒤집힌 REFUND 존재 여부로 중복 환불 체크
     */
    private void validateAlreadyRefunded(Transaction originalCharge) {
        boolean refunded = transactionRepository
                .existsBySenderIdAndReceiverIdAndTokenAmountAndPeriodAndTransactionType(
                        originalCharge.getReceiverId(), // donor
                        originalCharge.getSenderId(),   // system
                        originalCharge.getTokenAmount(),
                        originalCharge.getPeriod(),
                        Transaction.TransactionType.REFUND
                );

        if (refunded) {
            throw new BusinessException(
                    "CHARGE_ALREADY_REFUNDED",
                    "이미 환불된 충전 거래입니다.",
                    HttpStatus.CONFLICT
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

    private BlockchainTxResponse executeOnChainRefund(
            Account donorAccount,
            Transaction originalCharge
    ) throws Exception {

        BigInteger refundTokenAmount = toBlockchainTokenAmount(originalCharge.getTokenAmount());

        BlockchainTxResponse response = blockchainManagerService.refundDonorToken(
                donorAccount.getWalletAddress(),
                refundTokenAmount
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
            Transaction originalCharge,
            String txHash,
            String idempotencyKey
    ) {
        Transaction refundTransaction = Transaction.builder()
                .senderId(donorId)                    // donor
                .receiverId(originalCharge.getSenderId()) // system
                .transactionType(Transaction.TransactionType.REFUND)
                .tokenAmount(originalCharge.getTokenAmount())
                .period(originalCharge.getPeriod())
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
        return tokenAmount.multiply(BigDecimal.valueOf(1000)).longValue();
    }
}