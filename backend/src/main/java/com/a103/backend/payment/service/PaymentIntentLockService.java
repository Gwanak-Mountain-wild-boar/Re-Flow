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
public class PaymentIntentLockService {

    private static final Duration LOCK_TTL = Duration.ofSeconds(30);

    private final StringRedisTemplate stringRedisTemplate;

    private static final String RELEASE_LOCK_SCRIPT = """
        if redis.call('GET', KEYS[1]) == ARGV[1] then
            return redis.call('DEL', KEYS[1])
        else
            return 0
        end
        """;

    private final DefaultRedisScript<Long> releaseLockScript = createReleaseLockScript();

    public String acquireLock(String paymentId) {
        String key = buildLockKey(paymentId);
        String token = UUID.randomUUID().toString();

        Boolean success = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, token, LOCK_TTL);

        return Boolean.TRUE.equals(success) ? token : null;
    }

    public void releaseLock(String paymentId, String token) {
        if (token == null) {
            return;
        }

        stringRedisTemplate.execute(
                releaseLockScript,
                Collections.singletonList(buildLockKey(paymentId)),
                token
        );
    }

    private String buildLockKey(String paymentId) {
        return "lock:payment:intent:" + paymentId;
    }

    private DefaultRedisScript<Long> createReleaseLockScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(RELEASE_LOCK_SCRIPT);
        script.setResultType(Long.class);
        return script;
    }
}