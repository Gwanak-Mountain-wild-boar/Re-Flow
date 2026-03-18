package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

/**
 * P3 정책용 Redis 서비스
 *
 * [정책 목적]
 * - 동일 수혜자(beneficiary)와 동일 가맹점(store) 조합에 대해
 *   최근 24시간 동안 결제 횟수를 최대 8회로 제한한다.
 *
 * [Redis 자료구조]
 * - Sorted Set(ZSET) 사용
 *
 * [Redis Key 형식]
 * - payment:history:{beneficiaryId}:{storeUserId}
 *
 * 예시)
 * - payment:history:1001:2001
 *   → 수혜자 1001이 가맹점 2001에서 결제한 최근 24시간 기록 저장용 key
 *
 * [Redis에 저장되는 값]
 * - member : idempotencyKey
 *   → 결제 요청 1건을 구분하는 고유값
 *
 * - score : 결제 시각(epoch millis)
 *   → System.currentTimeMillis() 값
 *
 * 예시)
 * - key    = payment:history:1001:2001
 * - member = idem-12345
 * - score  = 1773817200000
 *
 * [동작 방식]
 * 1. 결제 검증 시 현재 시각 기준 24시간이 지난 기록을 먼저 제거한다.
 * 2. 제거 후 남아 있는 기록 개수를 센다.
 * 3. 개수가 8 이상이면 결제를 차단한다.
 * 4. 개수가 8 미만이면 현재 결제 요청을 Redis에 기록한다.
 *
 * [왜 단순 count가 아니라 기록을 저장하나]
 * - 이 정책은 "자정 초기화" 방식이 아니라 "최근 24시간" 기준이기 때문
 * - 따라서 각 결제의 발생 시각을 따로 저장해야 정확히 판단할 수 있다.
 *
 * 예시)
 * - 1일 14:00에 1번 결제
 * - 1일 15:00에 7번 결제
 * - 2일 14:30에 검증하면
 *   → 1일 14:00 기록은 24시간이 지나 만료 대상
 *   → 1일 15:00의 7건만 남음
 *   → 따라서 1건 추가 결제가 가능함
 *
 * [TTL]
 * - key 자체에는 24시간 + 1분 정도의 EXPIRE를 설정한다.
 * - 오래된 기록은 매 검증 시점마다 직접 제거하고,
 *   key는 더 이상 사용되지 않을 때 Redis에서 자연 삭제되도록 한다.
 *
 * [원자성]
 * - "오래된 기록 삭제 → 현재 개수 확인 → 가능하면 기록 추가"
 *   이 과정을 Lua script로 한 번에 처리한다.
 * - 이렇게 해야 동시에 여러 결제가 들어와도 race condition 없이 제한 가능하다.
 *
 * [Redis에서 직접 확인할 때 예시 명령어]
 * - ZRANGE payment:history:1001:2001 0 -1 WITHSCORES
 *   : 저장된 결제 기록(member)과 결제 시각(score)을 확인
 *
 * - ZCARD payment:history:1001:2001
 *   : 현재 남아 있는 최근 24시간 결제 기록 개수를 확인
 *
 * - TTL payment:history:1001:2001
 *   : 이 key가 Redis에서 몇 초 뒤 삭제되는지 확인
 *
 * [운영 해석]
 * - key 1개 = 특정 수혜자-특정 가맹점 조합의 최근 24시간 결제 기록
 * - member 1개 = 결제 요청 1건
 */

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