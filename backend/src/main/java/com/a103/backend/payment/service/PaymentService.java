package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.blockchain.dto.response.SpendTxResponse;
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

import java.math.BigDecimal;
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
    private final PaymentLockService paymentLockService;

    /**
     * 결제.
     *
     * 수혜자의 가맹점 결제를 처리하며,
     * 결제 전 정책 검증(P1~P4), 온체인 결제, 거래 내역 저장까지 담당한다.
     *
     * 처리 흐름:
     * 멱등성 검증 -> 사용자/계정 조회 -> P1 락 획득 -> PIN/계정 상태 검증
     * -> 잔액 검증(P1) -> 단건 한도 검증(P4) -> 결제 횟수 예약(P3)
     * -> 월 가맹점 한도 검증(P2) -> 온체인 결제 -> 거래 저장 -> 락 해제
     */
    public PaymentResponse pay(Authentication authentication, PaymentRequest request, String idempotencyKey) throws Exception {
        Integer beneficiaryId = extractUserId(authentication); // auth 붙으면 실제 구현 필요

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

        try {
            validatePin(beneficiary, request.getPinCode());
            validateAccountStatus(beneficiaryAccount, storeAccount);

            validateSinglePaymentP4(request.getAmount());
            validateBalanceP1(beneficiaryId, request.getAmount());

            reservePaymentP3(beneficiaryId, storeUser.getUserId(), idempotencyKey);

            validateStoreMonthlyLimitP2(
                    beneficiaryId,
                    storeUser.getUserId(),
                    request.getAmount()
            );

            SpendTxResponse txResult;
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

            Transaction transaction = savePaymentTransaction(
                    beneficiaryId,
                    storeUser.getUserId(),
                    request.getAmount(),
                    request.getPeriod(),
                    txResult.getTransactionHash(),
                    idempotencyKey
            );

            return PaymentResponse.builder()
                    .transactionId(transaction.getTransactionId())
                    .onchainTxHash(txResult.getTransactionHash())
                    .amount(transaction.getTokenAmount().longValue() * 1000)
                    .period(transaction.getPeriod())
                    .senderId(transaction.getSenderId())
                    .receiverId(transaction.getReceiverId())
                    .transactionType(transaction.getTransactionType().name())
                    .build();

        } finally {
            paymentLockService.releaseP1Lock(beneficiaryId, p1LockToken);
        }
    }

    /**
     * 인증 정보에서 현재 사용자 ID를 추출
     * Auth 붙으면 실제 principal 기반으로 교체 필요
     */
    private Integer extractUserId(Authentication authentication) {
//        CustomUserPrincipal principal = (CustomUserPrincipal) authentication.getPrincipal();
//        return principal.getUserId();
        return 0;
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
        // 현재는 평문 비교, 이후 passwordEncoder 등으로 교체 필요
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

    /**
     * P2 정책: 특정 가맹점 월 소비 금액이 월 배정액의 50%를 초과하는지 검증
     */
    private void validateStoreMonthlyLimitP2(Integer beneficiaryId, Integer storeUserId, Long amount) {
        String period = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyyMM"));

        Long monthlyAllowance = allocationQueryService.getMonthlyAllowance(beneficiaryId, period);
        Long spentAtThisStore = transactionRepository.sumPaymentAmountBySenderIdAndReceiverIdAndPeriod(
                beneficiaryId,
                storeUserId,
                period,
                Transaction.TransactionType.PAYMENT
        );

        long allowance = monthlyAllowance == null ? 0L : monthlyAllowance;
        long currentSpent = spentAtThisStore == null ? 0L : spentAtThisStore;
        long limit = allowance / 2;

        if (currentSpent + amount > limit) {
            throw new BusinessException(
                    "STORE_MONTHLY_LIMIT_EXCEEDED",
                    "단일 가맹점 월 소비 한도를 초과했습니다.",
                    HttpStatus.UNPROCESSABLE_ENTITY
            );
        }
    }

    /**
     * 블록체인에 실제 결제 트랜잭션 전송
     *
     * 현재 BlockchainManagerService.authorizeSpend 시그니처:
     * authorizeSpend(String beneficiaryAddress, long regionId, String storeAddress, BigInteger amount)
     */
    private SpendTxResponse executeOnChainPayment(
            Account beneficiaryAccount,
            Account storeAccount,
            Long amount,
            Integer regionId
    ) {
        try {
            return blockchainManagerService.authorizeSpend(
                    beneficiaryAccount.getWalletAddress(),
                    regionId.longValue(),
                    storeAccount.getWalletAddress(),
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

    /**
     * 결제 성공 내역을 DB 거래 기록으로 저장
     */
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
                    .tokenAmount(BigDecimal.valueOf(amount).divide(BigDecimal.valueOf(1000)))
                    .period(period)
                    .onchainTxHash(txHash)
                    .idempotencyKey(idempotencyKey)
                    .createdAt(LocalDateTime.now())
                    .build();

            return transactionRepository.save(transaction);
        } catch (Exception e) {
            log.error("결제 DB 저장 실패", e);
            throw new BusinessException(
                    "PAYMENT_DB_SAVE_FAILED",
                    "결제 저장 중 오류가 발생했습니다.",
                    HttpStatus.INTERNAL_SERVER_ERROR
            );
        }
    }
}