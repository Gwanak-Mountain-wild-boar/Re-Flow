package com.a103.backend.statistic.service;

import com.a103.backend.statistic.dto.redis.DailyStatisticsRedisDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsRedisService {
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyMMdd");

    private static final String DONATION_SUM = "donation_sum";
    private static final String DONATION_COUNT = "donation_count";
    private static final String TOKEN_USAGE_SUM = "token_usage_sum";
    private static final String UPDATED_AT = "updated_at";

    private final StringRedisTemplate stringRedisTemplate;

    public void increaseDonation(Integer regionId, long amount) {
        try {
            incrementRegionDonation(regionId, amount);
            incrementAllDonation(amount);
        } catch (Exception e) {
            log.error("Redis donation statistics update failed. regionId={}, amount={}", regionId, amount, e);
        }
    }

    public void increasePaymentUsage(Integer regionId, BigDecimal amount) {
        try {
            incrementRegionPayment(regionId, amount);
            incrementAllPayment(amount);
        } catch (Exception e) {
            log.error("Redis payment statistics update failed. regionId={}, amount={}", regionId, amount, e);
        }
    }

    public DailyStatisticsRedisDto getDailyStats(String statDay, Integer regionId) {
        String key = buildRegionKey(statDay, regionId);
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
        return toDto(statDay, regionId, entries);
    }

    public DailyStatisticsRedisDto getDailyAllStats(String statDay) {
        String key = buildAllKey(statDay);
        Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
        return toDto(statDay, null, entries);
    }

    public Map<Integer, DailyStatisticsRedisDto> getAllDailyStats(String statDay) {
        String pattern = "stats:daily:" + statDay + ":region:*";
        Set<String> keys = stringRedisTemplate.keys(pattern);

        Map<Integer, DailyStatisticsRedisDto> result = new HashMap<>();
        if (keys == null || keys.isEmpty()) {
            return result;
        }

        for (String key : keys) {
            Integer regionId = Integer.parseInt(key.substring(key.lastIndexOf(":") + 1));
            Map<Object, Object> entries = stringRedisTemplate.opsForHash().entries(key);
            result.put(regionId, toDto(statDay, regionId, entries));
        }
        return result;
    }

    public void deleteDailyStats(String statDay, Integer regionId) {
        stringRedisTemplate.delete(buildRegionKey(statDay, regionId));
    }

    public void deleteDailyAllStats(String statDay) {
        stringRedisTemplate.delete(buildAllKey(statDay));
    }

    private void incrementRegionDonation(Integer regionId, long amount) {
        String key = buildTodayRegionKey(regionId);
        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();

        ops.increment(key, DONATION_SUM, amount);
        ops.increment(key, DONATION_COUNT, 1L);
        ops.put(key, UPDATED_AT, String.valueOf(System.currentTimeMillis()));
        stringRedisTemplate.expire(key, Duration.ofDays(3));
    }

    private void incrementAllDonation(long amount) {
        String key = buildTodayAllKey();
        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();

        ops.increment(key, DONATION_SUM, amount);
        ops.increment(key, DONATION_COUNT, 1L);
        ops.put(key, UPDATED_AT, String.valueOf(System.currentTimeMillis()));
        stringRedisTemplate.expire(key, Duration.ofDays(3));
    }

    private void incrementRegionPayment(Integer regionId, BigDecimal amount) {
        String key = buildTodayRegionKey(regionId);
        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();

        ops.increment(key, TOKEN_USAGE_SUM, amount.doubleValue());
        ops.put(key, UPDATED_AT, String.valueOf(System.currentTimeMillis()));
        stringRedisTemplate.expire(key, Duration.ofDays(3));
    }

    private void incrementAllPayment(BigDecimal amount) {
        String key = buildTodayAllKey();
        HashOperations<String, Object, Object> ops = stringRedisTemplate.opsForHash();

        ops.increment(key, TOKEN_USAGE_SUM, amount.doubleValue());
        ops.put(key, UPDATED_AT, String.valueOf(System.currentTimeMillis()));
        stringRedisTemplate.expire(key, Duration.ofDays(3));
    }

    private String buildTodayRegionKey(Integer regionId) {
        String statDay = LocalDate.now(ZoneId.of("Asia/Seoul")).format(DAY_FORMATTER);
        return buildRegionKey(statDay, regionId);
    }

    private String buildTodayAllKey() {
        String statDay = LocalDate.now(ZoneId.of("Asia/Seoul")).format(DAY_FORMATTER);
        return buildAllKey(statDay);
    }

    private String buildRegionKey(String statDay, Integer regionId) {
        return "stats:daily:" + statDay + ":region:" + regionId;
    }

    private String buildAllKey(String statDay) {
        return "stats:daily:" + statDay + ":all";
    }

    private DailyStatisticsRedisDto toDto(String statDay, Integer regionId, Map<Object, Object> entries) {
        long donationSum = Long.parseLong(String.valueOf(entries.getOrDefault(DONATION_SUM, "0")));
        int donationCount = Integer.parseInt(String.valueOf(entries.getOrDefault(DONATION_COUNT, "0")));
        BigDecimal tokenUsageSum = new BigDecimal(String.valueOf(entries.getOrDefault(TOKEN_USAGE_SUM, "0")))
                .setScale(3, RoundingMode.HALF_UP);

        return DailyStatisticsRedisDto.builder()
                .statDay(statDay)
                .regionId(regionId)
                .donationSum(donationSum)
                .donationCount(donationCount)
                .tokenUsageSum(tokenUsageSum)
                .build();
    }
}