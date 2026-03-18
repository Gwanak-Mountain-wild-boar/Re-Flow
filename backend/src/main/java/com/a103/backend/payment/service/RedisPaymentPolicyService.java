package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedisPaymentPolicyService {

    private static final int PAYMENT_LIMIT = 8;
    private static final long WINDOW_MILLIS = 24 * 60 * 60 * 1000L;

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RESERVE_SCRIPT = """
        local key = KEYS[1]
        local member = ARGV[1]
        local now = tonumber(ARGV[2])
        local cutoff = tonumber(ARGV[3])
        local limit = tonumber(ARGV[4])
        local ttlSeconds = tonumber(ARGV[5])

        -- 24시간 지난 기록 제거
        redis.call('ZREMRANGEBYSCORE', key, '-inf', cutoff)

        -- 이미 같은 요청이 예약/기록돼 있으면 중복 요청으로 간주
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

    private static final String ROLLBACK_SCRIPT = """
        local key = KEYS[1]
        local member = ARGV[1]

        return redis.call('ZREM', key, member)
        """;

    private final DefaultRedisScript<Long> reserveScript = createReserveScript();
    private final DefaultRedisScript<Long> rollbackScript = createRollbackScript();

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

    public void rollbackReservedPayment(Integer beneficiaryId, Integer storeUserId, String idempotencyKey) {
        String key = buildHistoryKey(beneficiaryId, storeUserId);

        stringRedisTemplate.execute(
                rollbackScript,
                Collections.singletonList(key),
                idempotencyKey
        );
    }

    private String buildHistoryKey(Integer beneficiaryId, Integer storeUserId) {
        return "payment:history:" + beneficiaryId + ":" + storeUserId;
    }

    private DefaultRedisScript<Long> createReserveScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RESERVE_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }

    private DefaultRedisScript<Long> createRollbackScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(ROLLBACK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }

    public enum ReserveResult {
        RESERVED,
        LIMIT_EXCEEDED,
        DUPLICATE
    }
}