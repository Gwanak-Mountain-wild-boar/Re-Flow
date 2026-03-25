package com.a103.backend.common.util;

import com.a103.backend.common.exception.BusinessException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;

public final class TokenUnitConverter {

    private static final BigDecimal RAW_PER_TOKEN = BigDecimal.valueOf(1000);
    private static final BigDecimal CASH_PER_TOKEN = BigDecimal.valueOf(1000);
    private static final int SCALE = 3;

    private TokenUnitConverter() {
    }

    public static BigDecimal cashToDisplayToken(Long cashAmount) {
        if (cashAmount == null || cashAmount <= 0) {
            throw new BusinessException("INVALID_CASH_AMOUNT", "금액은 0보다 커야 합니다.", HttpStatus.BAD_REQUEST);
        }

        return BigDecimal.valueOf(cashAmount)
                .divide(CASH_PER_TOKEN, SCALE, RoundingMode.DOWN);
    }

    public static Long displayTokenToCash(BigDecimal tokenAmount) {
        validateDisplayToken(tokenAmount);

        try {
            return tokenAmount.multiply(CASH_PER_TOKEN).longValueExact();
        } catch (ArithmeticException e) {
            throw new BusinessException("INVALID_TOKEN_AMOUNT", "현금 환산에 실패했습니다.", HttpStatus.BAD_REQUEST);
        }
    }

    public static BigInteger displayTokenToRaw(BigDecimal tokenAmount) {
        validateDisplayToken(tokenAmount);

        try {
            return tokenAmount.multiply(RAW_PER_TOKEN).toBigIntegerExact();
        } catch (ArithmeticException e) {
            throw new BusinessException("INVALID_TOKEN_AMOUNT", "토큰 수량은 소수점 셋째 자리까지만 허용됩니다.", HttpStatus.BAD_REQUEST);
        }
    }

    public static BigDecimal rawToDisplayToken(BigInteger rawAmount) {
        if (rawAmount == null) {
            return BigDecimal.ZERO.setScale(SCALE, RoundingMode.DOWN);
        }

        return new BigDecimal(rawAmount)
                .divide(RAW_PER_TOKEN, SCALE, RoundingMode.DOWN);
    }

    private static void validateDisplayToken(BigDecimal tokenAmount) {
        if (tokenAmount == null || tokenAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("INVALID_TOKEN_AMOUNT", "토큰 수량은 0보다 커야 합니다.", HttpStatus.BAD_REQUEST);
        }

        if (tokenAmount.scale() > SCALE) {
            throw new BusinessException("INVALID_TOKEN_AMOUNT", "토큰 수량은 소수점 셋째 자리까지만 허용됩니다.", HttpStatus.BAD_REQUEST);
        }
    }
}