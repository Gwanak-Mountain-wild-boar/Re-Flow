package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.SpendTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.common.security.CurrentUserProvider;
import com.a103.backend.common.util.TokenUnitConverter;
import com.a103.backend.payment.dto.redis.PaymentIntentRedisDto;
import com.a103.backend.payment.dto.request.PaymentRequest;
import com.a103.backend.payment.dto.response.PaymentResponse;
import com.a103.backend.transaction.entity.Transaction;
import com.a103.backend.transaction.repository.TransactionRepository;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    /**
     * 500.000 토큰 = 500,000원
     */
    private static final BigDecimal SINGLE_PAYMENT_LIMIT_TOKEN = new BigDecimal("500.000");
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final RedisPaymentPolicyService redisPaymentPolicyService;
    private final BlockchainManagerService blockchainManagerService;
    private final AllocationQueryService allocationQueryService;
    private final PaymentLockService paymentLockService;
    private final PaymentIntentRedisService paymentIntentRedisService;
    private final PaymentIntentLockService paymentIntentLockService;
    private final CurrentUserProvider currentUserProvider;
    private final PasswordEncoder passwordEncoder;

    public PaymentResponse pay(String authorizationHeader, PaymentRequest request, String idempotencyKey) throws Exception {
        Integer beneficiaryId = currentUserProvider.getCurrentUserId(authorizationHeader);
        String period = currentPeriod();

        validateIdempotency(idempotencyKey);
        validatePaymentAmount(request.getAmount());

        PaymentIntentRedisDto paymentIntent = null;
        String paymentIntentLockToken = null;

        if (request.getPaymentId() != null && !request.getPaymentId().isBlank()) {
            paymentIntent = validatePaymentIntent(
                    request.getPaymentId(),
                    request.getStoreUserId(),
                    request.getAmount()
            );

            paymentIntentLockToken = paymentIntentLockService.acquireLock(request.getPaymentId());
            if (paymentIntentLockToken == null) {
                throw new BusinessException(
                        "PAYMENT_ALREADY_IN_PROGRESS",
                        "이미 해당 QR 결제가 처리 중입니다.",
                        HttpStatus.CONFLICT
                );
            }
        }

        User beneficiary = userRepository.findById(beneficiaryId)
                .orElseThrow(() -> new BusinessException(
                        "USER_NOT_FOUND",
                        "사용자를 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        Account beneficiaryAccount = accountRepository.findById(beneficiaryId)
                .orElseThrow(() -> new BusinessException(
                        "ACCOUNT_NOT_FOUND",
                        "계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        User storeUser = userRepository.findById(request.getStoreUserId())
                .orElseThrow(() -> new BusinessException(
                        "STORE_NOT_FOUND",
                        "가맹점을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        validateStoreRole(storeUser);

        Account storeAccount = accountRepository.findById(storeUser.getUserId())
                .orElseThrow(() -> new BusinessException(
                        "STORE_ACCOUNT_NOT_FOUND",
                        "가맹점 계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        String p1LockToken = paymentLockService.acquireP1Lock(beneficiaryId);
        if (p1LockToken == null) {
            throw new BusinessException(
                    "PAYMENT_IN_PROGRESS",
                    "현재 해당 사용자의 결제가 처리 중입니다. 잠시 후 다시 시도해주세요.",
                    HttpStatus.CONFLICT
            );
        }

        boolean p3Reserved = false;

        try {
            validatePin(beneficiary, request.getPinCode());
            validateAccountStatus(beneficiaryAccount, storeAccount);

            validateSinglePaymentLimit(request.getAmount());
            validateBalanceP1(beneficiaryId, request.getAmount());

            reservePaymentP3(beneficiaryId, storeUser.getUserId(), idempotencyKey);
            p3Reserved = true;

            validateStoreMonthlyLimitP2(
                    beneficiaryId,
                    storeUser.getUserId(),
                    request.getAmount(),
                    period
            );

            SpendTxResponse txResult = executeOnChainPayment(
                    beneficiaryAccount,
                    storeAccount,
                    request.getAmount(),
                    beneficiary.getRegionCode()
            );

            Transaction transaction;
            try {
                transaction = savePaymentTransaction(
                        beneficiaryId,
                        storeUser.getUserId(),
                        request.getAmount(),
                        period,
                        txResult.getTransactionHash(),
                        idempotencyKey
                );
            } catch (Exception e) {
                rollbackReservedPaymentQuietly(beneficiaryId, storeUser.getUserId(), idempotencyKey);

                log.error(
                        "CRITICAL - 온체인 결제 성공 후 DB 저장 실패. beneficiaryId={}, storeUserId={}, paymentId={}, tokenAmount={}, txHash={}, idempotencyKey={}",
                        beneficiaryId,
                        storeUser.getUserId(),
                        request.getPaymentId(),
                        request.getAmount(),
                        txResult.getTransactionHash(),
                        idempotencyKey,
                        e
                );

                throw new BusinessException(
                        "PAYMENT_DB_SAVE_FAILED_AFTER_ONCHAIN_SUCCESS",
                        "블록체인 결제는 성공했지만 내부 저장에 실패했습니다. 관리자 확인이 필요합니다.",
                        HttpStatus.INTERNAL_SERVER_ERROR
                );
            }

            if (paymentIntent != null) {
                try {
                    paymentIntentRedisService.markCompleted(request.getPaymentId());
                } catch (Exception e) {
                    log.error(
                            "WARN - 결제 성공 후 payment intent completed 처리 실패. paymentId={}, beneficiaryId={}, storeUserId={}, tokenAmount={}",
                            request.getPaymentId(),
                            beneficiaryId,
                            storeUser.getUserId(),
                            request.getAmount(),
                            e
                    );
                }
            }

            return PaymentResponse.builder()
                    .transactionId(transaction.getTransactionId())
                    .onchainTxHash(txResult.getTransactionHash())
                    .paymentTokenAmount(transaction.getTokenAmount())
                    .paymentCashAmount(TokenUnitConverter.displayTokenToCash(transaction.getTokenAmount()))
                    .period(transaction.getPeriod())
                    .senderId(transaction.getSenderId())
                    .receiverId(transaction.getReceiverId())
                    .transactionType(transaction.getTransactionType().name())
                    .build();

        } catch (Exception e) {
            if (p3Reserved) {
                rollbackReservedPaymentQuietly(beneficiaryId, storeUser.getUserId(), idempotencyKey);
            }
            throw e;
        } finally {
            paymentLockService.releaseP1Lock(beneficiaryId, p1LockToken);

            if (request.getPaymentId() != null && paymentIntentLockToken != null) {
                paymentIntentLockService.releaseLock(request.getPaymentId(), paymentIntentLockToken);
            }
        }
    }

    private PaymentIntentRedisDto validatePaymentIntent(
            String paymentId,
            Integer requestStoreId,
            BigDecimal requestTokenAmount
    ) {
        PaymentIntentRedisDto intent = paymentIntentRedisService.get(paymentId)
                .orElseThrow(() -> new BusinessException(
                        "PAYMENT_INTENT_NOT_FOUND",
                        "결제 요청이 존재하지 않거나 이미 만료되었습니다.",
                        HttpStatus.NOT_FOUND
                ));

        if (paymentIntentRedisService.isExpired(intent)) {
            try {
                paymentIntentRedisService.markExpired(paymentId);
            } catch (Exception e) {
                log.error("payment intent 만료 처리 실패. paymentId={}", paymentId, e);
            }

            throw new BusinessException(
                    "PAYMENT_INTENT_EXPIRED",
                    "결제 요청이 만료되었습니다.",
                    HttpStatus.GONE
            );
        }

        if (!"pending".equalsIgnoreCase(intent.getStatus())) {
            if ("completed".equalsIgnoreCase(intent.getStatus())) {
                throw new BusinessException(
                        "PAYMENT_ALREADY_COMPLETED",
                        "이미 완료된 결제입니다.",
                        HttpStatus.CONFLICT
                );
            }

            if ("expired".equalsIgnoreCase(intent.getStatus())) {
                throw new BusinessException(
                        "PAYMENT_INTENT_EXPIRED",
                        "결제 요청이 만료되었습니다.",
                        HttpStatus.GONE
                );
            }

            throw new BusinessException(
                    "INVALID_PAYMENT_STATUS",
                    "결제 요청 상태가 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (!String.valueOf(requestStoreId).equals(intent.getStoreId())) {
            throw new BusinessException(
                    "PAYMENT_STORE_MISMATCH",
                    "결제 요청의 가맹점 정보가 일치하지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        BigDecimal intentTokenAmount = normalizeDisplayToken(intent.getAmount());
        BigDecimal requestNormalized = normalizeDisplayToken(requestTokenAmount);

        if (intentTokenAmount.compareTo(requestNormalized) != 0) {
            throw new BusinessException(
                    "PAYMENT_AMOUNT_MISMATCH",
                    "결제 요청의 금액이 일치하지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return intent;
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

    private void validatePin(User beneficiary, String pinCode) {
        if (beneficiary.getPinCodeHash() == null || !passwordEncoder.matches(pinCode, beneficiary.getPinCodeHash())) {
            throw new BusinessException(
                    "INVALID_PIN_CODE",
                    "핀번호가 일치하지 않습니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    private void validateAccountStatus(Account beneficiaryAccount, Account storeAccount) {
        if (beneficiaryAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "BENEFICIARY_ACCOUNT_INACTIVE",
                    "사용자 계정이 비활성 상태입니다.",
                    HttpStatus.FORBIDDEN
            );
        }

        if (storeAccount.getStatus() != Account.AccountStatus.ACTIVATED) {
            throw new BusinessException(
                    "STORE_ACCOUNT_INACTIVE",
                    "가맹점 계정이 비활성 상태입니다.",
                    HttpStatus.FORBIDDEN
            );
        }
    }

    private void validateStoreRole(User storeUser) {
        if (storeUser.getRoleType() == null || !"STORE".equals(storeUser.getRoleType().name())) {
            throw new BusinessException(
                    "INVALID_STORE_ROLE",
                    "가맹점 계정이 아닙니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private void validatePaymentAmount(BigDecimal tokenAmount) {
        if (tokenAmount == null || tokenAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_AMOUNT",
                    "결제 토큰 수량이 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (tokenAmount.scale() > 3) {
            throw new BusinessException(
                    "INVALID_AMOUNT",
                    "결제 토큰 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    private BigDecimal normalizeDisplayToken(BigDecimal tokenAmount) {
        validatePaymentAmount(tokenAmount);
        return tokenAmount.setScale(3, RoundingMode.DOWN);
    }

    private void validateBalanceP1(Integer beneficiaryId, BigDecimal tokenAmount) {
        BigDecimal availableBalance = allocationQueryService.getAvailableBalance(beneficiaryId);
        if (availableBalance == null || availableBalance.compareTo(tokenAmount) < 0) {
            throw new BusinessException(
                    "INSUFFICIENT_BALANCE",
                    "잔액이 부족합니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    private void validateSinglePaymentLimit(BigDecimal tokenAmount) {
        if (tokenAmount.compareTo(SINGLE_PAYMENT_LIMIT_TOKEN) > 0) {
            throw new BusinessException(
                    "SINGLE_PAYMENT_LIMIT_EXCEEDED",
                    "단건 결제 상한을 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    private void reservePaymentP3(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        RedisPaymentPolicyService.ReserveResult result =
                redisPaymentPolicyService.reservePaymentSlot(beneficiaryId, storeUserId, idempotencyKey);

        switch (result) {
            case RESERVED -> { }
            case LIMIT_EXCEEDED -> throw new BusinessException(
                    "DAILY_PAYMENT_LIMIT_EXCEEDED",
                    "동일 가맹점 하루 결제 횟수 제한을 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
            default -> throw new BusinessException(
                    "PAYMENT_RESERVE_FAILED",
                    "결제 예약 처리에 실패했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }

    private void validateStoreMonthlyLimitP2(Integer beneficiaryId, Integer storeUserId, BigDecimal tokenAmount, String period) {
        BigDecimal monthlyAllowance = transactionRepository.sumTokenAmountByReceiverIdAndPeriodAndType(
                beneficiaryId,
                period,
                Transaction.TransactionType.DISTRIBUTION
        );

        BigDecimal spentAtThisStore = transactionRepository.sumPaymentTokenAmountBySenderIdAndReceiverIdAndPeriod(
                beneficiaryId,
                storeUserId,
                period,
                Transaction.TransactionType.PAYMENT
        );

        BigDecimal allowance = monthlyAllowance == null ? BigDecimal.ZERO : monthlyAllowance;
        BigDecimal currentSpent = spentAtThisStore == null ? BigDecimal.ZERO : spentAtThisStore;
        // BigDecimal storeLimit = allowance.divide(BigDecimal.valueOf(2), 3, RoundingMode.DOWN);
        BigDecimal storeLimit = BigDecimal.valueOf(10000000);

        if (currentSpent.add(tokenAmount).compareTo(storeLimit) > 0) {
            throw new BusinessException(
                    "STORE_MONTHLY_LIMIT_EXCEEDED",
                    "동일 가맹점 월 결제 한도를 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    private SpendTxResponse executeOnChainPayment(
            Account beneficiaryAccount,
            Account storeAccount,
            BigDecimal tokenAmount,
            Integer regionCode
    ) throws Exception {
        if (regionCode == null) {
            throw new BusinessException(
                    "REGION_NOT_FOUND",
                    "사용자 지역 정보가 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        BigInteger rawAmount = TokenUnitConverter.displayTokenToRaw(tokenAmount);

        return blockchainManagerService.authorizeSpend(
                beneficiaryAccount.getWalletAddress(),
                regionCode.longValue(),
                storeAccount.getWalletAddress(),
                rawAmount
        );
    }

    private Transaction savePaymentTransaction(
            Integer senderId,
            Integer receiverId,
            BigDecimal tokenAmount,
            String period,
            String txHash,
            String idempotencyKey
    ) {
        Transaction transaction = Transaction.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .transactionType(Transaction.TransactionType.PAYMENT)
                .tokenAmount(tokenAmount.setScale(3, RoundingMode.DOWN))
                .period(period)
                .onchainTxHash(txHash)
                .idempotencyKey(idempotencyKey)
                .build();

        return transactionRepository.save(transaction);
    }

    private void rollbackReservedPaymentQuietly(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        try {
            redisPaymentPolicyService.rollbackReservedPayment(beneficiaryId, storeUserId, idempotencyKey);
        } catch (Exception rollbackEx) {
            log.error(
                    "P3 예약 롤백 실패 - beneficiaryId={}, storeUserId={}, idempotencyKey={}",
                    beneficiaryId,
                    storeUserId,
                    idempotencyKey,
                    rollbackEx
            );
        }
    }

    private String currentPeriod() {
        return YearMonth.now(KOREA_ZONE).format(PERIOD_FORMATTER);
    }
}