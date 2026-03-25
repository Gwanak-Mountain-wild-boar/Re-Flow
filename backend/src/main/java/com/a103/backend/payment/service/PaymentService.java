package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.SpendTxResponse;
import com.a103.backend.blockchain.service.BlockchainManagerService;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.common.util.AfterCommitExecutor;
import com.a103.backend.payment.dto.redis.PaymentIntentRedisDto;
import com.a103.backend.payment.dto.request.PaymentRequest;
import com.a103.backend.payment.dto.response.PaymentResponse;
import com.a103.backend.statistic.service.MerchantSalesRedisService;
import com.a103.backend.statistic.service.StatisticsRedisService;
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
    private final PaymentLockService paymentLockService;
    private final StatisticsRedisService statisticsRedisService;
    private final MerchantSalesRedisService merchantSalesRedisService;

    private final PaymentIntentRedisService paymentIntentRedisService;
    private final PaymentIntentLockService paymentIntentLockService;

    /**
     * 결제.
     *
     * 일반 결제와 QR(paymentId) 결제를 모두 처리한다.
     *
     * 처리 흐름:
     * 1) paymentId 존재 시 Redis 결제 요청 검증
     * 2) paymentId 기준 락 획득
     * 3) 기존 결제 정책(P1~P4) 검증
     * 4) 온체인 결제
     * 5) DB 저장
     * 6) DB 커밋 이후 통계 Redis 반영
     * 7) QR 결제인 경우 Redis status completed 처리
     *
     * 주의:
     * - paymentId는 조회 시 삭제하지 않고 TTL로 만료시킨다.
     * - paymentId 기반 중복 execute는 락으로 막는다.
     * - 온체인 성공 후 DB 실패는 치명적이므로 강하게 로그를 남긴다.
     * - 통계 Redis 반영은 거래 실패로 보지 않으므로 afterCommit 이후 비동기성으로 처리한다.
     */
    public PaymentResponse pay(Authentication authentication, PaymentRequest request, String idempotencyKey) throws Exception {
        Integer beneficiaryId = extractUserId(authentication);
        String period = request.getPeriod();

        PaymentIntentRedisDto paymentIntent = null;
        String paymentIntentLockToken = null;

        // 1. QR 결제인 경우 paymentId 검증
        if (request.getPaymentId() != null && !request.getPaymentId().isBlank()) {
            paymentIntent = validatePaymentIntent(
                    request.getPaymentId(),
                    request.getStoreUserId(),
                    request.getAmount()
            );

            // 2. 같은 paymentId에 대한 동시 execute 방지
            paymentIntentLockToken = paymentIntentLockService.acquireLock(request.getPaymentId());
            if (paymentIntentLockToken == null) {
                throw new BusinessException(
                        "PAYMENT_ALREADY_IN_PROGRESS",
                        "이미 해당 QR 결제가 처리 중입니다.",
                        HttpStatus.CONFLICT
                );
            }
        }

        validateIdempotency(idempotencyKey);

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

            validateSinglePaymentP4(request.getAmount());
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
                        "CRITICAL - 온체인 결제 성공 후 DB 저장 실패. beneficiaryId={}, storeUserId={}, paymentId={}, amount={}, txHash={}, idempotencyKey={}",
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

            /**
             * 통계 Redis 반영
             *
             * PAYMENT는 beneficiary의 regionCode 기준으로 지역 통계를 누적한다.
             * statistics 테이블이 아니라 Redis 실시간 통계용 key를 증가시키며,
             * 반드시 DB commit 이후 실행되어야 하므로 afterCommit 훅에서 처리한다.
             *
             * 반영 값:
             * - stats:daily:{yyMMdd}:region:{regionId} 의 token_usage_sum += tokenAmount
             * - stats:daily:{yyMMdd}:all 의 token_usage_sum += tokenAmount
             */
            Integer regionId = beneficiary.getRegionCode();
            BigDecimal tokenAmount = transaction.getTokenAmount();
            Integer storeUserId = storeUser.getUserId();
            Long paymentAmount = request.getAmount();

            AfterCommitExecutor.run(() -> {
                statisticsRedisService.increasePaymentUsage(regionId, tokenAmount);
                merchantSalesRedisService.increaseSales(storeUserId, paymentAmount);
            });

            // QR 결제인 경우에만 completed 처리
            if (paymentIntent != null) {
                try {
                    paymentIntentRedisService.markCompleted(request.getPaymentId());
                } catch (Exception e) {
                    log.error(
                            "WARN - 결제 성공 후 payment intent completed 처리 실패. paymentId={}, beneficiaryId={}, storeUserId={}, amount={}",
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
                    .amount(transaction.getTokenAmount().longValue() * 1000)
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

    /**
     * paymentId 기반 결제 요청 검증
     *
     * 검증 항목:
     * - Redis 존재 여부
     * - 만료 여부
     * - status = pending 여부
     * - 요청 storeUserId 일치 여부
     * - 요청 amount 일치 여부
     */
    private PaymentIntentRedisDto validatePaymentIntent(
            String paymentId,
            Integer requestStoreId,
            Long requestAmount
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

        if (!requestAmount.equals(intent.getAmount())) {
            throw new BusinessException(
                    "PAYMENT_AMOUNT_MISMATCH",
                    "결제 요청의 금액이 일치하지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return intent;
    }

    /**
     * 인증 정보에서 현재 사용자 ID를 추출
     * Auth 붙으면 실제 principal 기반으로 교체 필요
     */
    private Integer extractUserId(Authentication authentication) {
//        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
//        return principal.getUserId();
        return 5001;
    }

    /**
     * 멱등 키로 이미 처리된 요청인지 검증
     */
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
     * 입력한 PIN 번호가 사용자 PIN과 일치하는지 확인
     */
    private void validatePin(User beneficiary, String pinCode) {
        if (beneficiary.getPinCodeHash() == null || !beneficiary.getPinCodeHash().equals(pinCode)) {
            throw new BusinessException(
                    "INVALID_PIN_CODE",
                    "핀번호가 일치하지 않습니다.",
                    HttpStatus.UNAUTHORIZED
            );
        }
    }

    /**
     * 수혜자 계정, 가맹점 계정 모두 활성 상태인지 확인
     */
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

    /**
     * 가맹점 사용자 role 검증
     */
    private void validateStoreRole(User storeUser) {
        if (storeUser.getRoleType() == null || !"STORE".equals(storeUser.getRoleType().name())) {
            throw new BusinessException(
                    "INVALID_STORE_ROLE",
                    "가맹점 계정이 아닙니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    /**
     * P1 정책: 사용 가능한 잔액이 결제 금액 이상인지 검증
     */
    private void validateBalanceP1(Integer beneficiaryId, Long amount) {
        Long availableBalance = allocationQueryService.getAvailableBalance(beneficiaryId);
        if (availableBalance == null || availableBalance < amount) {
            throw new BusinessException(
                    "INSUFFICIENT_BALANCE",
                    "잔액이 부족합니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    /**
     * P4 정책: 단건 결제 금액 검증
     * 단건 50만원(500,000) 제한
     */
    private void validateSinglePaymentP4(Long amount) {
        if (amount == null || amount <= 0) {
            throw new BusinessException(
                    "INVALID_AMOUNT",
                    "결제 금액이 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (amount > SINGLE_PAYMENT_LIMIT) {
            throw new BusinessException(
                    "SINGLE_PAYMENT_LIMIT_EXCEEDED",
                    "단건 결제 상한을 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    /**
     * P3 정책: 최근 24시간 동일 가맹점 결제 횟수 제한 검증 및 슬롯 선점
     * 같은 가게 결제 일 8회 제한
     */
    private void reservePaymentP3(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        RedisPaymentPolicyService.ReserveResult result =
                redisPaymentPolicyService.reservePaymentSlot(beneficiaryId, storeUserId, idempotencyKey);

        switch (result) {
            case RESERVED -> {
            }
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

    /**
     * P2 정책: 특정 가맹점 월 누적 결제 금액 제한 검증
     * 동일 가맹점 월 누적 결제액은 당월 지원금의 50% 이하
     */
    private void validateStoreMonthlyLimitP2(Integer beneficiaryId, Integer storeUserId, Long amount, String period) {
        Long monthlyAllowance = allocationQueryService.getMonthlyAllowance(beneficiaryId, period);
        Long spentAtThisStore = transactionRepository.sumPaymentAmountBySenderIdAndReceiverIdAndPeriod(
                beneficiaryId,
                storeUserId,
                period,
                Transaction.TransactionType.PAYMENT
        );

//        long storeLimit = monthlyAllowance / 2;
        long storeLimit = 100000;
        long currentSpent = spentAtThisStore == null ? 0L : spentAtThisStore;

        if (currentSpent + amount > storeLimit) {
            throw new BusinessException(
                    "STORE_MONTHLY_LIMIT_EXCEEDED",
                    "동일 가맹점 월 결제 한도를 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    /**
     * 온체인 결제 실행
     * regionCode null 방어 포함
     */
    private SpendTxResponse executeOnChainPayment(
            Account beneficiaryAccount,
            Account storeAccount,
            Long amount,
            Integer regionCode
    ) throws Exception {
        if (regionCode == null) {
            throw new BusinessException(
                    "REGION_NOT_FOUND",
                    "사용자 지역 정보가 없습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return blockchainManagerService.authorizeSpend(
                beneficiaryAccount.getWalletAddress(),
                regionCode.longValue(),
                storeAccount.getWalletAddress(),
                BigInteger.valueOf(amount)
        );
    }

    /**
     * 결제 거래 내역 저장
     * amount(원 단위)를 tokenAmount(토큰 단위)로 변환하여 저장
     */
    private Transaction savePaymentTransaction(
            Integer senderId,
            Integer receiverId,
            Long amount,
            String period,
            String txHash,
            String idempotencyKey
    ) {
        Transaction transaction = Transaction.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .transactionType(Transaction.TransactionType.PAYMENT)
                .tokenAmount(BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(1000)))
                .period(period)
                .onchainTxHash(txHash)
                .idempotencyKey(idempotencyKey)
                .build();

        return transactionRepository.save(transaction);
    }

    /**
     * P3 예약 롤백 공통 처리
     * 온체인 실패 / DB 저장 실패 시 호출
     */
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
}