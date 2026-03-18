package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.payment.dto.request.PaymentRequest;
import com.a103.backend.payment.dto.response.PaymentResponse;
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
import org.web3j.abi.datatypes.Int;

import java.math.BigInteger;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private static final long SINGLE_PAYMENT_LIMIT = 500_000L;
    private static final int DAILY_PAYMENT_LIMIT = 8;

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final RedisPaymentPolicyService redisPaymentPolicyService;
    private final BlockchainManagerService blockchainManagerService;
    private final AllocationQueryService allocationQueryService;

    public PaymentResponse pay(Authentication authentication, PaymentRequest request, String idempotencyKey) throws Exception {
        Integer beneficiaryId = extractUserId(authentication); // extractUserId auth가 붙으면 다시 개발 필요

        validateIdempotency(idempotencyKey);

        User beneficiary = userRepository.findById(beneficiaryId)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "사용자를 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

        Account beneficiaryAccount = accountRepository.findById(beneficiaryId)
                .orElseThrow(() -> new BusinessException("ACCOUNT_NOT_FOUND", "계정을 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

        User storeUser = userRepository.findById(request.getStoreUserId())
                .orElseThrow(() -> new BusinessException("STORE_NOT_FOUND", "가맹점을 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

        Account storeAccount = accountRepository.findById(storeUser.getUserId())
                .orElseThrow(() -> new BusinessException("STORE_ACCOUNT_NOT_FOUND", "가맹점 계정을 찾을 수 없습니다.", HttpStatus.NOT_FOUND));

        // 1. PIN 검증
        validatePin(beneficiary, request.getPinCode());

        // 2. BLACKLISTED 검증
        validateAccountStatus(beneficiaryAccount, storeAccount);

        // 3. P1 잔액 검증
        validateBalanceP1(beneficiaryId, request.getAmount());

        // 4. P4 단건 결제 상한
        validateSinglePaymentP4(request.getAmount());

        // 5. P2 단일 가맹점 월 소비 한도 (A안: transactions SUM)
        validateStoreMonthlyLimitP2(beneficiaryId, storeUser.getUserId(), request.getAmount());

        // 6. P3 일 결제 횟수 제한 -> 성공시 기록 redis 저장
        reservePaymentP3(beneficiaryId, storeUser.getUserId(), idempotencyKey);

        // 7. 온체인 결제
        BlockchainManagerService.TxResult txResult;
        try {
            txResult = executeOnChainPayment(
                    beneficiaryAccount,
                    storeAccount,
                    request.getAmount(),
                    beneficiary.getRegionCode()
            );
        } catch (Exception e) {
            redisPaymentPolicyService.rollbackReservedPayment(
                    beneficiaryId,
                    storeUser.getUserId(),
                    idempotencyKey
            );
            throw e;
        }

        // 8. DB 저장
        Transaction transaction = savePaymentTransaction(
                beneficiaryId,
                storeUser.getUserId(),
                request.getAmount(),
                request.getPeriod(),
                txResult.getTxHash(),
                idempotencyKey
        );

        return PaymentResponse.builder()
                .transactionId(transaction.getTransactionId())
                .onchainTxHash(txResult.getTxHash())
                .amount(transaction.getTokenAmount())
                .period(transaction.getPeriod())
                .senderId(transaction.getSenderId())
                .receiverId(transaction.getReceiverId())
                .transactionType(transaction.getTransactionType().name())
                .build();
    }

    private Integer extractUserId(Authentication authentication) {
//        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
//        return principal.getUserId();
        return 0;
    }

    private void validateIdempotency(String idempotencyKey) {
        if (transactionRepository.existsByIdempotencyKey(idempotencyKey)) {
            throw new BusinessException("DUPLICATE_REQUEST", "이미 처리된 요청입니다.", HttpStatus.CONFLICT);
        }
    }

    private void validatePin(User beneficiary, String pinCode) {
        // 지금은 해시 비교 안 하고 평문 비교
        if (beneficiary.getPinCodeHash() == null || !beneficiary.getPinCodeHash().equals(pinCode)) {
            throw new BusinessException("INVALID_PIN_CODE", "핀번호가 일치하지 않습니다.", HttpStatus.UNAUTHORIZED);
        }
    }

    private void validateAccountStatus(Account beneficiaryAccount, Account storeAccount) {
        if (beneficiaryAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException("BENEFICIARY_ACCOUNT_INACTIVE", "사용자 계정이 비활성 상태입니다.", HttpStatus.FORBIDDEN);
        }

        if (storeAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException("STORE_ACCOUNT_INACTIVE", "가맹점 계정이 비활성 상태입니다.", HttpStatus.FORBIDDEN);
        }
    }

    private void validateBalanceP1(Integer beneficiaryId, Long amount) {
        Long availableBalance = allocationQueryService.getAvailableBalance(beneficiaryId);
        if (availableBalance < amount) {
            throw new BusinessException("INSUFFICIENT_BALANCE", "잔액이 부족합니다.", HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    private void validateSinglePaymentP4(Long amount) {
        if (amount == null || amount <= 0) {
            throw new BusinessException("INVALID_AMOUNT", "결제 금액이 올바르지 않습니다.", HttpStatus.BAD_REQUEST);
        }
        if (amount > SINGLE_PAYMENT_LIMIT) {
            throw new BusinessException("SINGLE_PAYMENT_LIMIT_EXCEEDED", "단건 결제 상한을 초과했습니다.", HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    private void reservePaymentP3(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        RedisPaymentPolicyService.ReserveResult result =
                redisPaymentPolicyService.reservePaymentSlot(beneficiaryId, storeUserId, idempotencyKey);

        switch (result) {
            case RESERVED -> {
                // 정상 진행
            }
            case LIMIT_EXCEEDED -> throw new BusinessException(
                    "DAILY_PAYMENT_LIMIT_EXCEEDED",
                    "최근 24시간 동안 해당 가맹점에서 결제 가능 횟수를 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
            case DUPLICATE -> throw new BusinessException(
                    "IDEMPOTENCY_CONFLICT",
                    "이미 처리 중이거나 처리된 요청입니다.",
                    HttpStatus.CONFLICT
            );
        }
    }

    private void validateStoreMonthlyLimitP2(Integer beneficiaryId, Integer storeUserId, Long amount) {
        String period = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));

        Long monthlyAllowance = allocationQueryService.getMonthlyAllowance(beneficiaryId, period);
        Long spentAtThisStore = transactionRepository.sumPaymentAmountBySenderIdAndReceiverIdAndPeriod(
                beneficiaryId, storeUserId, period, Transaction.TransactionType.PAYMENT
        );

        long currentSpent = spentAtThisStore == null ? 0L : spentAtThisStore;
        long limit = monthlyAllowance / 2;

        if (currentSpent + amount > limit) {
            throw new BusinessException("STORE_MONTHLY_LIMIT_EXCEEDED", "단일 가맹점 월 소비 한도를 초과했습니다.", HttpStatus.UNPROCESSABLE_ENTITY);
        }
    }

    private BlockchainManagerService.TxResult executeOnChainPayment(
            Account beneficiaryAccount,
            Account storeAccount,
            Long amount,
            Integer regionId
    ) {
        try {
            String beneficiaryPrivateKey = beneficiaryAccount.getEncryptedWalletKey(); // 지금은 평문 저장

            return blockchainManagerService.authorizeSpend(
                    beneficiaryPrivateKey,
                    storeAccount.getWalletAddress(),
                    regionId.longValue(),
                    BigInteger.valueOf(amount)
            );

        } catch (Exception e) {
            log.error("온체인 결제 실패", e);
            throw new BusinessException(
                    "ONCHAIN_PAYMENT_FAILED",
                    "온체인 결제에 실패했습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private Transaction savePaymentTransaction(
            Integer senderId,
            Integer receiverId,
            Long amount,
            String period,
            String txHash,
            String idempotencyKey
    ) {
        try {
            Transaction transaction = Transaction.builder()
                    .senderId(senderId)
                    .receiverId(receiverId)
                    .transactionType(Transaction.TransactionType.PAYMENT)
                    .tokenAmount(amount)
                    .period(period)
                    .onChainTxHash(txHash)
                    .idempotencyKey(idempotencyKey)
                    .createdAt(LocalDateTime.now())
                    .build();

            return transactionRepository.save(transaction);
        } catch (Exception e) {
            log.error("결제 DB 저장 실패", e);
            throw new BusinessException("PAYMENT_DB_SAVE_FAILED", "결제 저장 중 오류가 발생했습니다.", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}