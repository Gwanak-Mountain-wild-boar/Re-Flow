package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RedisPaymentPolicyService {

    private final StringRedisTemplate stringRedisTemplate;

    public int getTodayPaymentCount(Integer beneficiaryId) {
        String key = buildTodayCountKey(beneficiaryId);
        String value = stringRedisTemplate.opsForValue().get(key);
        return value == null ? 0 : Integer.parseInt(value);
    }

    public void increaseDailyPaymentCount(Integer beneficiaryId) {
        String key = buildTodayCountKey(beneficiaryId);
        Long count = stringRedisTemplate.opsForValue().increment(key);

        if (count != null && count == 1L) {
            stringRedisTemplate.expire(key, getSecondsUntilTomorrow());
        }
    }

    private String buildTodayCountKey(Integer beneficiaryId) {
        return "payment:daily-count:" + beneficiaryId + ":" + LocalDate.now();
    }

    private Duration getSecondsUntilTomorrow() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrow = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, tomorrow);
    }
}