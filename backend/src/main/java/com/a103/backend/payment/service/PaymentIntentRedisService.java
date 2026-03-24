package com.a103.backend.payment.service;

import com.a103.backend.payment.dto.redis.PaymentIntentRedisDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentIntentRedisService {

    private static final Duration PENDING_TTL = Duration.ofMinutes(5);
    private static final Duration FINAL_STATE_TTL = Duration.ofMinutes(1);

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public PaymentIntentRedisDto create(Integer storeId, String storeName, Long amount) {
        String paymentId = UUID.randomUUID().toString().replace("-", "");
        Instant now = Instant.now();
        Instant expiredAt = now.plus(5, ChronoUnit.MINUTES);

        PaymentIntentRedisDto dto = PaymentIntentRedisDto.builder()
                .paymentId(paymentId)
                .storeId(String.valueOf(storeId))
                .storeName(storeName)
                .amount(amount)
                .status("pending")
                .createdAt(now.toString())
                .expiredAt(expiredAt.toString())
                .build();

        save(dto, PENDING_TTL);
        return dto;
    }

    public Optional<PaymentIntentRedisDto> get(String paymentId) {
        try {
            String value = stringRedisTemplate.opsForValue().get(buildKey(paymentId));
            if (value == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(value, PaymentIntentRedisDto.class));
        } catch (Exception e) {
            throw new RuntimeException("결제 요청 Redis 조회 실패", e);
        }
    }

    public void markCompleted(String paymentId) {
        PaymentIntentRedisDto dto = get(paymentId)
                .orElseThrow(() -> new RuntimeException("결제 요청이 존재하지 않습니다. paymentId=" + paymentId));

        dto.setStatus("completed");
        save(dto, FINAL_STATE_TTL);
    }

    public void markExpired(String paymentId) {
        PaymentIntentRedisDto dto = get(paymentId)
                .orElseThrow(() -> new RuntimeException("결제 요청이 존재하지 않습니다. paymentId=" + paymentId));

        dto.setStatus("expired");
        save(dto, FINAL_STATE_TTL);
    }

    public boolean isExpired(PaymentIntentRedisDto dto) {
        return Instant.now().isAfter(Instant.parse(dto.getExpiredAt()));
    }

    private void save(PaymentIntentRedisDto dto, Duration ttl) {
        try {
            stringRedisTemplate.opsForValue().set(
                    buildKey(dto.getPaymentId()),
                    objectMapper.writeValueAsString(dto),
                    ttl
            );
        } catch (Exception e) {
            throw new RuntimeException("결제 요청 Redis 저장 실패", e);
        }
    }

    private String buildKey(String paymentId) {
        return "payment:intent:" + paymentId;
    }
}