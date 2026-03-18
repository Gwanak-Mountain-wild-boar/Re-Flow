package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class RedisPaymentPolicyService {

    private static final int DAILY_PAYMENT_LIMIT = 8;
    private static final long WINDOW_MILLIS = 24 * 60 * 60 * 1000L;

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 최근 24시간 기준 동일 수혜자-동일 가맹점 결제 횟수 조회
     */
    public long getRecent24HourPaymentCount(Integer beneficiaryId, Integer storeUserId) {
        String key = buildHistoryKey(beneficiaryId, storeUserId);
        long now = System.currentTimeMillis();
        long cutoff = now - WINDOW_MILLIS;

        // 24시간 지난 기록 제거
        stringRedisTemplate.opsForZSet().removeRangeByScore(key, 0, cutoff);

        Long count = stringRedisTemplate.opsForZSet().zCard(key);
        return count == null ? 0L : count;
    }

    /**
     * 최근 24시간 기준 결제 가능 여부
     */
    public boolean isPaymentAllowed(Integer beneficiaryId, Integer storeUserId) {
        return getRecent24HourPaymentCount(beneficiaryId, storeUserId) < DAILY_PAYMENT_LIMIT;
    }

    /**
     * 결제 성공 후 기록 추가
     * member는 중복 방지를 위해 idempotencyKey 사용 권장
     */
    public void recordPayment(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        String key = buildHistoryKey(beneficiaryId, storeUserId);
        long now = System.currentTimeMillis();

        ZSetOperations<String, String> zSetOps = stringRedisTemplate.opsForZSet();
        zSetOps.add(key, idempotencyKey, now);

        // 혹시 오래된 찌꺼기 정리
        long cutoff = now - WINDOW_MILLIS;
        zSetOps.removeRangeByScore(key, 0, cutoff);

        // 키 자체는 마지막 기록 이후 24시간 뒤 자연 삭제되도록 설정
        stringRedisTemplate.expire(key, Duration.ofHours(24).plusMinutes(1));
    }

    private String buildHistoryKey(Integer beneficiaryId, Integer storeUserId) {
        return "payment:history:" + beneficiaryId + ":" + storeUserId;
    }
}