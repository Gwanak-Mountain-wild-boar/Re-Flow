package com.a103.backend.refund.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

/**
 * 기부자 충전 환불(REFUND) 전용 분산 락 서비스.
 *
 * 동일 기부자에 대한 동시 환불을 막기 위해 Redis 기반 락을 사용한다.
 * 락 값에는 UUID 토큰을 저장하고, 해제 시에는 자신이 획득한 락만 삭제하도록 Lua 스크립트를 사용한다.
 */
@Service
@RequiredArgsConstructor
public class RefundLockService {

    /**
     * 락 유지 시간.
     * 비정상 종료 시 영구 락이 남지 않도록 TTL을 둔다.
     */
    private static final Duration LOCK_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 현재 락 소유자 토큰과 요청 토큰이 일치할 때만 락을 해제하는 Lua 스크립트.
     */
    private static final String RELEASE_LOCK_SCRIPT = """
        if redis.call('GET', KEYS[1]) == ARGV[1] then
            return redis.call('DEL', KEYS[1])
        else
            return 0
        end
        """;

    private final DefaultRedisScript<Long> releaseLockScript = createReleaseLockScript();

    /**
     * 동일 기부자 환불에 대한 락을 획득한다.
     *
     * 락 획득에 성공하면 이후 해제 검증에 사용할 토큰을 반환하고,
     * 이미 다른 요청이 락을 점유 중이면 null을 반환한다.
     */
    public String acquireRefundLock(Integer donorId) {
        String key = buildRefundLockKey(donorId);
        String token = UUID.randomUUID().toString();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, token, LOCK_TTL);

        if (Boolean.TRUE.equals(success)) {
            return token;
        }

        return null;
    }

    /**
     * 현재 요청이 락 소유자인 경우에만 환불 락을 해제한다.
     */
    public void releaseRefundLock(Integer donorId, String token) {
        if (token == null) {
            return;
        }

        String key = buildRefundLockKey(donorId);

        stringRedisTemplate.execute(
                releaseLockScript,
                Collections.singletonList(key),
                token
        );
    }

    /**
     * 기부자 기준 환불 락 키를 생성한다.
     */
    private String buildRefundLockKey(Integer donorId) {
        return "lock:charge:refund:donor:" + donorId;
    }

    /**
     * 락 해제용 Lua 스크립트를 Redis 실행 객체로 생성한다.
     */
    private DefaultRedisScript<Long> createReleaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }
}