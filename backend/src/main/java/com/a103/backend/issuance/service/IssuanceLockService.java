package com.a103.backend.issuance.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

/**
 * 토큰 발급 동시성 제어용 Redis 락 서비스.
 *
 * 동일 accountId에 대해 동시에 여러 발급 요청이 들어오는 것을 방지한다.
 */
@Service
@RequiredArgsConstructor
public class IssuanceLockService {

    /**
     * 발급 락 유지 시간.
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
     * accountId 기준 발급 락을 획득한다.
     *
     * 성공 시 해제에 사용할 토큰을 반환하고,
     * 이미 다른 요청이 점유 중이면 null을 반환한다.
     */
    public String acquireIssuanceLock(Integer accountId) {
        String key = buildLockKey(accountId);
        String token = UUID.randomUUID().toString();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, token, LOCK_TTL);

        if (Boolean.TRUE.equals(success)) {
            return token;
        }

        return null;
    }

    /**
     * 현재 요청이 락 소유자인 경우에만 발급 락을 해제한다.
     */
    public void releaseIssuanceLock(Integer accountId, String token) {
        if (token == null) {
            return;
        }

        String key = buildLockKey(accountId);

        stringRedisTemplate.execute(
                releaseLockScript,
                Collections.singletonList(key),
                token
        );
    }

    /**
     * accountId 기준 발급 락 키를 생성한다.
     */
    private String buildLockKey(Integer accountId) {
        return "lock:issuance:account:" + accountId;
    }

    /**
     * 락 해제용 Lua 스크립트를 생성한다.
     */
    private DefaultRedisScript<Long> createReleaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }
}