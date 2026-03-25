package com.a103.backend.statistic.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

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

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 결제 성공 후 가맹점 매출 Redis 반영.
     *
     * - 오늘 일매출만 유지
     * - 이번 달 월매출만 유지
     * - 일별 key는 다음 날 00:00:00에 만료
     * - 월별 key는 다음 달 1일 00:00:00에 만료
     *
     * 저장 구조:
     * - 일매출: store:sales:daily:{yyyyMMdd}   (Hash)
     *      field = {storeId}
     *      value = 오늘 해당 가맹점 누적 매출(원화)
     *
     * - 월매출: store:sales:monthly:{yyyyMM}   (Hash)
     *      field = {storeId}
     *      value = 이번 달 해당 가맹점 누적 매출(원화)
     */
    public void increaseSales(Integer storeUserId, Long amount) {
        validateInput(storeUserId, amount);

        try {
            incrementDailySales(storeUserId, amount);
            incrementMonthlySales(storeUserId, amount);
        } catch (Exception e) {
            log.error("가맹점 매출 Redis 반영 실패. storeUserId={}, amount={}", storeUserId, amount, e);
        }
    }

    /**
     * 오늘 특정 가맹점 일매출 조회
     */
    public long getTodaySales(Integer storeUserId) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");

        String key = buildTodayDailyKey();
        Object value = stringRedisTemplate.opsForHash().get(key, String.valueOf(storeUserId));
        return parseLong(value);
    }

    /**
     * 이번 달 특정 가맹점 월매출 조회
     */
    public long getCurrentMonthSales(Integer storeUserId) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");

        String key = buildCurrentMonthKey();
        Object value = stringRedisTemplate.opsForHash().get(key, String.valueOf(storeUserId));
        return parseLong(value);
    }

    private void incrementDailySales(Integer storeUserId, Long amount) {
        String key = buildTodayDailyKey();
        String field = String.valueOf(storeUserId);

        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();
        ops.increment(key, field, amount);

        expireAtNextDayMidnight(key);
    }

    private void incrementMonthlySales(Integer storeUserId, Long amount) {
        String key = buildCurrentMonthKey();
        String field = String.valueOf(storeUserId);

        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();
        ops.increment(key, field, amount);

        expireAtNextMonthStart(key);
    }

    private String buildTodayDailyKey() {
        String day = LocalDate.now(KST).format(DAILY_KEY_FORMATTER);
        return "store:sales:daily:" + day;
    }

    private String buildCurrentMonthKey() {
        String month = YearMonth.now(KST).format(MONTHLY_KEY_FORMATTER);
        return "store:sales:monthly:" + month;
    }

    /**
     * 다음 날 00:00:00 KST 기준으로 만료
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
     * 다음 달 1일 00:00:00 KST 기준으로 만료
     */
    private void expireAtNextMonthStart(String key) {
        LocalDateTime nextMonthStart = YearMonth.now(KST).plusMonths(1).atDay(1).atStartOfDay();
        Instant expireAt = nextMonthStart.atZone(KST).toInstant();

        Boolean result = stringRedisTemplate.expireAt(key, expireAt);
        if (Boolean.FALSE.equals(result)) {
            log.warn("월매출 key expireAt 설정 실패. key={}, expireAt={}", key, expireAt);
        }
    }

    private void validateInput(Integer storeUserId, Long amount) {
        Objects.requireNonNull(storeUserId, "storeUserId must not be null");
        Objects.requireNonNull(amount, "amount must not be null");

        if (amount < 0) {
            throw new IllegalArgumentException("amount must be greater than or equal to 0");
        }
    }

    private long parseLong(Object value) {
        if (value == null) {
            return 0L;
        }
        return Long.parseLong(String.valueOf(value));
    }
}