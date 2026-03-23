package com.a103.backend.donation.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

/**
 * 기부자 DONATION 전용 분산 락 서비스.
 *
 * 동일 기부자에 대한 동시 기부를 막기 위해 Redis 기반 락을 사용한다.
 * 락 값에는 UUID 토큰을 저장하고, 해제 시에는 자신이 획득한 락만 삭제하도록 Lua 스크립트를 사용한다.
 */
@Service
@RequiredArgsConstructor
public class DonationLockService {

    private static final Duration LOCK_TTL = Duration.ofSeconds(60);

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RELEASE_LOCK_SCRIPT = """
        if redis.call('GET', KEYS[1]) == ARGV[1] then
            return redis.call('DEL', KEYS[1])
        else
            return 0
        end
        """;

    private final DefaultRedisScript<Long> releaseLockScript = createReleaseLockScript();

    public String acquireDonationLock(Integer donorId) {
        String key = buildDonationLockKey(donorId);
        String token = UUID.randomUUID().toString();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, token, LOCK_TTL);

        return Boolean.TRUE.equals(success) ? token : null;
    }

    public void releaseDonationLock(Integer donorId, String token) {
        if (token == null) {
            return;
        }

        String key = buildDonationLockKey(donorId);

        stringRedisTemplate.execute(
                releaseLockScript,
                Collections.singletonList(key),
                token
        );
    }

    private String buildDonationLockKey(Integer donorId) {
        return "lock:donation:donor:" + donorId;
    }

    private DefaultRedisScript<Long> createReleaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }
}