package com.a103.backend.issuance.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 토큰 발급 요청의 멱등성 보장을 위한 Redis 서비스.
 *
 * 같은 Idempotency-Key 요청이 중복 처리되지 않도록
 * 요청 시작 전에 키를 선점하고, 실패 시 해제한다.
 */
@Service
@RequiredArgsConstructor
public class IssuanceIdempotencyService {

    /**
     * 처리 중 상태 TTL.
     * 온체인 호출 + DB 저장이 끝날 때까지 중복 진입을 막는다.
     */
    private static final Duration PROCESSING_TTL = Duration.ofMinutes(5);

    /**
     * 성공 완료 상태 TTL.
     * 일정 시간 동안 같은 키 재요청을 차단한다.
     */
    private static final Duration COMPLETED_TTL = Duration.ofHours(24);

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * Idempotency-Key를 선점한다.
     *
     * 성공 시 true, 이미 존재하면 false를 반환한다.
     */
    public boolean reserve(String idempotencyKey) {
        String key = buildKey(idempotencyKey);
        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, "PROCESSING", PROCESSING_TTL);

        return Boolean.TRUE.equals(success);
    }

    /**
     * 발급 처리 성공 후 키를 COMPLETED 상태로 전환한다.
     */
    public void markCompleted(String idempotencyKey) {
        String key = buildKey(idempotencyKey);
        stringRedisTemplate.opsForValue().set(key, "COMPLETED", COMPLETED_TTL);
    }

    /**
     * 발급 처리 실패 시 선점한 키를 제거한다.
     */
    public void release(String idempotencyKey) {
        String key = buildKey(idempotencyKey);
        stringRedisTemplate.delete(key);
    }

    /**
     * 현재 멱등 키 상태를 조회한다.
     */
    public String getStatus(String idempotencyKey) {
        return stringRedisTemplate.opsForValue().get(buildKey(idempotencyKey));
    }

    /**
     * 발급 멱등성 Redis 키를 생성한다.
     */
    private String buildKey(String idempotencyKey) {
        return "idem:issuance:" + idempotencyKey;
    }
}