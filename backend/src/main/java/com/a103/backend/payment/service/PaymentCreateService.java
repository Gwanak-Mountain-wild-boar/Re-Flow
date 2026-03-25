package com.a103.backend.payment.service;

import com.a103.backend.account.entity.Account;
import com.a103.backend.account.repository.AccountRepository;
import com.a103.backend.common.exception.BusinessException;
import com.a103.backend.payment.dto.redis.PaymentIntentRedisDto;
import com.a103.backend.payment.dto.request.PaymentCreateRequest;
import com.a103.backend.payment.dto.response.PaymentCreateResponse;
import com.a103.backend.user.entity.User;
import com.a103.backend.user.repository.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentCreateService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PaymentIntentRedisService paymentIntentRedisService;

    public PaymentCreateResponse create(Authentication authentication, PaymentCreateRequest request) {
        Integer storeId = extractUserId(authentication);

        User storeUser = userRepository.findById(storeId)
                .orElseThrow(() -> new BusinessException(
                        "STORE_NOT_FOUND",
                        "가맹점을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        Account storeAccount = accountRepository.findById(storeId)
                .orElseThrow(() -> new BusinessException(
                        "STORE_ACCOUNT_NOT_FOUND",
                        "가맹점 계정을 찾을 수 없습니다.",
                        HttpStatus.NOT_FOUND
                ));

        validateStore(storeUser, storeAccount);

        BigDecimal tokenAmount = normalizeAmount(request.getAmount());

        PaymentIntentRedisDto saved = paymentIntentRedisService.create(
                storeId,
                storeUser.getName(),
                tokenAmount
        );

        return PaymentCreateResponse.builder()
                .paymentId(saved.getPaymentId())
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .expiredAt(saved.getExpiredAt())
                .build();
    }

    private Integer extractUserId(Authentication authentication) {
        // TODO: JWT/Principal 연동 후 교체
        return 2001;
    }

    private void validateStore(User storeUser, Account storeAccount) {
        if (storeUser.getRoleType() == null || !"STORE".equals(storeUser.getRoleType().name())) {
            throw new BusinessException(
                    "INVALID_STORE_ROLE",
                    "가맹점 계정만 결제 요청을 생성할 수 있습니다.",
                    HttpStatus.BAD_REQUEST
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

    private BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_AMOUNT",
                    "결제 토큰 수량이 올바르지 않습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (amount.scale() > 3) {
            throw new BusinessException(
                    "INVALID_AMOUNT",
                    "결제 토큰 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return amount.setScale(3, RoundingMode.DOWN);
    }
}