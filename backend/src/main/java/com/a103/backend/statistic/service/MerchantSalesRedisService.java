package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.response.StoreDailySalesResponse;
import com.a103.backend.statistic.dto.response.StoreMonthlySalesResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class MerchantSalesRedisService {

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DAILY_KEY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter MONTHLY_KEY_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");
    private static final BigDecimal KRW_PER_TOKEN = new BigDecimal("1000");

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 결제 성공 후 가맹점 매출 Redis 반영
     *
     * 저장 기준:
     * - Redis에는 원화(Long) 기준으로만 저장
     * - 토큰값은 조회 시 원화 / 1000 으로 계산
     *
     * key 구조:
     * - 일매출:   store:sales:daily:{yyyyMMdd}
     * - 월매출:   store:sales:monthly:{yyyyMM}
     *
     * field:
     * - storeUserId
     *
     * value:
     * - 누적 원화 금액
     */
    public void increaseSales(Integer storeUserId, Long amountKrw) {
        validateInput(storeUserId, amountKrw);

        try {
            incrementDailySales(storeUserId, amountKrw);
            incrementMonthlySales(storeUserId, amountKrw);
        } catch (Exception e) {
            log.error("가맹점 매출 Redis 반영 실패. storeUserId={}, amountKrw={}", storeUserId, amountKrw, e);
        }
    }

    /**
     * 오늘 특정 가맹점 일매출 조회
     */
    public StoreDailySalesResponse getTodaySales(Integer storeUserId) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");

        String statDate = LocalDate.now(KST).format(DAILY_KEY_FORMATTER);
        String key = buildDailyKey(statDate);
        Object value = stringRedisTemplate.opsForHash().get(key, String.valueOf(storeUserId));

        long salesAmountKrw = parseLong(value);

        return StoreDailySalesResponse.builder()
                .storeUserId(storeUserId)
                .statDate(statDate)
                .salesAmountKrw(salesAmountKrw)
                .salesAmountToken(convertKrwToToken(salesAmountKrw))
                .build();
    }

    /**
     * 이번 달 특정 가맹점 월매출 조회
     */
    public StoreMonthlySalesResponse getCurrentMonthSales(Integer storeUserId) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");

        String statMonth = YearMonth.now(KST).format(MONTHLY_KEY_FORMATTER);
        String key = buildMonthlyKey(statMonth);
        Object value = stringRedisTemplate.opsForHash().get(key, String.valueOf(storeUserId));

        long salesAmountKrw = parseLong(value);

        return StoreMonthlySalesResponse.builder()
                .storeUserId(storeUserId)
                .statMonth(statMonth)
                .salesAmountKrw(salesAmountKrw)
                .salesAmountToken(convertKrwToToken(salesAmountKrw))
                .build();
    }

    private void incrementDailySales(Integer storeUserId, Long amountKrw) {
        String statDate = LocalDate.now(KST).format(DAILY_KEY_FORMATTER);
        String key = buildDailyKey(statDate);
        String field = String.valueOf(storeUserId);

        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();
        ops.increment(key, field, amountKrw);

        expireAtNextDayMidnight(key);
    }

    private void incrementMonthlySales(Integer storeUserId, Long amountKrw) {
        String statMonth = YearMonth.now(KST).format(MONTHLY_KEY_FORMATTER);
        String key = buildMonthlyKey(statMonth);
        String field = String.valueOf(storeUserId);

        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();
        ops.increment(key, field, amountKrw);

        expireAtNextMonthStart(key);
    }

    private String buildDailyKey(String statDate) {
        return "store:sales:daily:" + statDate;
    }

    private String buildMonthlyKey(String statMonth) {
        return "store:sales:monthly:" + statMonth;
    }

    /**
     * 다음 날 00:00:00 KST 만료
     */
    private void expireAtNextDayMidnight(String key) {
        LocalDateTime nextMidnight = LocalDate.now(KST).plusDays(1).atStartOfDay();
        Instant expireAt = nextMidnight.atZone(KST).toInstant();

        Boolean result = stringRedisTemplate.expireAt(key, expireAt);
        if (Boolean.FALSE.equals(result)) {
            log.warn("일매출 key expireAt 설정 실패. key={}, expireAt={}", key, expireAt);
        }
    }

    /**
     * 다음 달 1일 00:00:00 KST 만료
     */
    private void expireAtNextMonthStart(String key) {
        LocalDateTime nextMonthStart = YearMonth.now(KST).plusMonths(1).atDay(1).atStartOfDay();
        Instant expireAt = nextMonthStart.atZone(KST).toInstant();

        Boolean result = stringRedisTemplate.expireAt(key, expireAt);
        if (Boolean.FALSE.equals(result)) {
            log.warn("월매출 key expireAt 설정 실패. key={}, expireAt={}", key, expireAt);
        }
    }

    private BigDecimal convertKrwToToken(long amountKrw) {
        return BigDecimal.valueOf(amountKrw)
                .divide(KRW_PER_TOKEN, 3, RoundingMode.HALF_UP);
    }

    private void validateInput(Integer storeUserId, Long amountKrw) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");
        Objects.requireNonNull(amountKrw, "amountKrw must not be null");

        if (amountKrw < 0) {
            throw new IllegalArgumentException("amountKrw must be greater than or equal to 0");
        }
    }

    private long parseLong(Object value) {
        if (value == null) {
            return 0L;
        }
        return Long.parseLong(String.valueOf(value));
    }
}