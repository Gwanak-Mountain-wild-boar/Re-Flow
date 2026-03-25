package com.a103.backend.common.util;

import com.a103.backend.common.exception.BusinessException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;

public final class TokenUnitConverter {

    private static final BigDecimal RAW_PER_TOKEN = BigDecimal.valueOf(1000);
    private static final BigDecimal CASH_PER_TOKEN = BigDecimal.valueOf(1000);
    private static final int DISPLAY_SCALE = 3;

    private TokenUnitConverter() {
    }

    /**
     * 표시 토큰 -> raw
     * 예: 10.000 토큰 -> 10000 raw
     */
    public static BigInteger displayTokenToRaw(BigDecimal displayTokenAmount) {
        validateDisplayToken(displayTokenAmount);

        BigDecimal raw = displayTokenAmount.multiply(RAW_PER_TOKEN);

        try {
            return raw.toBigIntegerExact();
        } catch (ArithmeticException e) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "토큰 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    /**
     * raw -> 표시 토큰
     * 예: 10000 raw -> 10.000 토큰
     */
    public static BigDecimal rawToDisplayToken(BigInteger rawAmount) {
        if (rawAmount == null) {
            return BigDecimal.ZERO.setScale(DISPLAY_SCALE, RoundingMode.DOWN);
        }

        return new BigDecimal(rawAmount)
                .divide(RAW_PER_TOKEN, DISPLAY_SCALE, RoundingMode.DOWN);
    }

    /**
     * 표시 토큰 -> 원화
     * 예: 10.000 토큰 -> 10000원
     */
    public static Long displayTokenToCash(BigDecimal displayTokenAmount) {
        validateDisplayToken(displayTokenAmount);

        BigDecimal cash = displayTokenAmount.multiply(CASH_PER_TOKEN);

        try {
            return cash.longValueExact();
        } catch (ArithmeticException e) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "현금 환산에 실패했습니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }

    /**
     * 원화 -> 표시 토큰
     * 예: 10000원 -> 10.000 토큰
     */
    public static BigDecimal cashToDisplayToken(Long cashAmount) {
        if (cashAmount == null || cashAmount <= 0) {
            throw new BusinessException(
                    "INVALID_CASH_AMOUNT",
                    "금액은 0보다 커야 합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        return BigDecimal.valueOf(cashAmount)
                .divide(CASH_PER_TOKEN, DISPLAY_SCALE, RoundingMode.DOWN);
    }

    private static void validateDisplayToken(BigDecimal displayTokenAmount) {
        if (displayTokenAmount == null || displayTokenAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "토큰 수량은 0보다 커야 합니다.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (displayTokenAmount.scale() > DISPLAY_SCALE) {
            throw new BusinessException(
                    "INVALID_TOKEN_AMOUNT",
                    "토큰 수량은 소수점 셋째 자리까지만 허용됩니다.",
                    HttpStatus.BAD_REQUEST
            );
        }
    }
}