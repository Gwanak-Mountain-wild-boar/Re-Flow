package com.a103.backend.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentLockService {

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

    public String acquireP1Lock(Integer beneficiaryId) {
        String key = buildP1LockKey(beneficiaryId);
        String token = UUID.randomUUID().toString();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, token, LOCK_TTL);

        if (Boolean.TRUE.equals(success)) {
            return token;
        }

        return null;
    }

    public void releaseP1Lock(Integer beneficiaryId, String token) {
        if (token == null) {
            return;
        }

        String key = buildP1LockKey(beneficiaryId);

        stringRedisTemplate.execute(
                releaseLockScript,
                Collections.singletonList(key),
                token
        );
    }

    private String buildP1LockKey(Integer beneficiaryId) {
        return "lock:payment:p1:beneficiary:" + beneficiaryId;
    }

    private DefaultRedisScript<Long> createReleaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }
}