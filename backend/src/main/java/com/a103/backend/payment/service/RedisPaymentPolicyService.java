package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;

/**
 * P3 정책 검증용 Redis 서비스.
 *
 * 동일 수혜자-가맹점 조합에 대해 최근 24시간 결제 횟수를 제한하며,
 * 검증과 예약을 Lua 스크립트로 원자적으로 처리한다.
 */
@Service
@RequiredArgsConstructor
public class RedisPaymentPolicyService {

    /**
     * 최근 24시간 내 동일 가맹점 결제 가능 최대 횟수.
     */
    private static final int PAYMENT_LIMIT = 8;

    /**
     * 결제 횟수 제한 검사 기준 시간 범위(24시간).
     */
    private static final long WINDOW_MILLIS = 24 * 60 * 60 * 1000L;

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 결제 슬롯 예약 스크립트.
     *
     * 처리 순서:
     * 오래된 기록 삭제 -> 중복 요청 확인 -> 현재 개수 확인 -> 가능 시 예약 추가
     *
     * 반환값:
     * 0 = 횟수 초과
     * 1 = 예약 성공
     * 2 = 중복 요청
     */
    private static final String RESERVE_SCRIPT = """
        local key = KEYS[1]
        local member = ARGV[1]
        local now = tonumber(ARGV[2])
        local cutoff = tonumber(ARGV[3])
        local limit = tonumber(ARGV[4])
        local ttlSeconds = tonumber(ARGV[5])

        redis.call('ZREMRANGEBYSCORE', key, '-inf', cutoff)

        if redis.call('ZSCORE', key, member) then
            return 2
        end

        local count = redis.call('ZCARD', key)
        if count >= limit then
            return 0
        end

        redis.call('ZADD', key, now, member)
        redis.call('EXPIRE', key, ttlSeconds)

        return 1
        """;

    /**
     * 예약한 결제 기록을 롤백하는 스크립트.
     */
    private static final String ROLLBACK_SCRIPT = """
        local key = KEYS[1]
        local member = ARGV[1]

        return redis.call('ZREM', key, member)
        """;

    private final DefaultRedisScript<Long> reserveScript = createReserveScript();
    private final DefaultRedisScript<Long> rollbackScript = createRollbackScript();

    /**
     * P3 정책 기준으로 결제 슬롯을 예약한다.
     *
     * 예약 성공 시 RESERVED,
     * 최근 24시간 횟수 초과 시 LIMIT_EXCEEDED,
     * 동일 멱등 키 중복 요청이면 DUPLICATE를 반환한다.
     */
    public ReserveResult reservePaymentSlot(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        String key = buildHistoryKey(beneficiaryId, storeUserId);

        long now = System.currentTimeMillis();
        long cutoff = now - WINDOW_MILLIS;
        long ttlSeconds = Duration.ofHours(24).plusMinutes(1).getSeconds();

        Long result = stringRedisTemplate.execute(
                reserveScript,
                Collections.singletonList(key),
                idempotencyKey,
                String.valueOf(now),
                String.valueOf(cutoff),
                String.valueOf(PAYMENT_LIMIT),
                String.valueOf(ttlSeconds)
        );

        if (result == null) {
            throw new IllegalStateException("Redis reserve script returned null");
        }

        if (result == 1L) {
            return ReserveResult.RESERVED;
        }
        if (result == 0L) {
            return ReserveResult.LIMIT_EXCEEDED;
        }
        if (result == 2L) {
            return ReserveResult.DUPLICATE;
        }

        throw new IllegalStateException("Unknown Redis reserve result: " + result);
    }

    /**
     * 온체인 결제 실패 등으로 예약한 결제 기록을 제거한다.
     */
    public void rollbackReservedPayment(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        String key = buildHistoryKey(beneficiaryId, storeUserId);

        stringRedisTemplate.execute(
                rollbackScript,
                Collections.singletonList(key),
                idempotencyKey
        );
    }

    /**
     * 수혜자-가맹점 조합별 결제 이력 Redis 키를 생성한다.
     */
    private String buildHistoryKey(Integer beneficiaryId, Integer storeUserId) {
        return "payment:history:" + beneficiaryId + ":" + storeUserId;
    }

    /**
     * 결제 예약용 Lua 스크립트를 생성한다.
     */
    private DefaultRedisScript<Long> createReserveScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RESERVE_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 결제 롤백용 Lua 스크립트를 생성한다.
     */
    private DefaultRedisScript<Long> createRollbackScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(ROLLBACK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 결제 예약 결과.
     */
    public enum ReserveResult {
        RESERVED,
        LIMIT_EXCEEDED,
        DUPLICATE
    }
}