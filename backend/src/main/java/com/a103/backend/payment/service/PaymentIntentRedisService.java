package com.a103.backend.payment.service;

import com.a103.backend.payment.dto.redis.PaymentIntentRedisDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentIntentRedisService {

    private static final String KEY_PREFIX = "payment:intent:";
    private static final long TTL_MINUTES = 5L;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public PaymentIntentRedisDto create(Integer storeId, String storeName, BigDecimal amount) {
        String paymentId = generatePaymentId();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiredAt = now.plusMinutes(TTL_MINUTES);

        PaymentIntentRedisDto dto = PaymentIntentRedisDto.builder()
                .paymentId(paymentId)
                .storeId(String.valueOf(storeId))
                .storeName(storeName)
                .amount(amount)
                .status("pending")
                .createdAt(now.format(DATE_TIME_FORMATTER))
                .expiredAt(expiredAt.format(DATE_TIME_FORMATTER))
                .build();

        save(dto);
        return dto;
    }

    public Optional<PaymentIntentRedisDto> get(String paymentId) {
        String key = buildKey(paymentId);
        String value = redisTemplate.opsForValue().get(key);

        if (value == null || value.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(objectMapper.readValue(value, PaymentIntentRedisDto.class));
        } catch (JsonProcessingException e) {
            return Optional.empty();
        }
    }

    public void markCompleted(String paymentId) {
        PaymentIntentRedisDto dto = get(paymentId).orElse(null);
        if (dto == null) {
            return;
        }

        dto.setStatus("completed");
        save(dto);
    }

    public void markExpired(String paymentId) {
        PaymentIntentRedisDto dto = get(paymentId).orElse(null);
        if (dto == null) {
            return;
        }

        dto.setStatus("expired");
        save(dto);
    }

    public boolean isExpired(PaymentIntentRedisDto dto) {
        if (dto == null || dto.getExpiredAt() == null) {
            return true;
        }

        LocalDateTime expiredAt = LocalDateTime.parse(dto.getExpiredAt(), DATE_TIME_FORMATTER);
        return LocalDateTime.now().isAfter(expiredAt);
    }

    private void save(PaymentIntentRedisDto dto) {
        try {
            String key = buildKey(dto.getPaymentId());
            String value = objectMapper.writeValueAsString(dto);

            long ttlSeconds = calculateTtlSeconds(dto);
            redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("payment intent redis 저장 실패", e);
        }
    }

    private long calculateTtlSeconds(PaymentIntentRedisDto dto) {
        LocalDateTime expiredAt = LocalDateTime.parse(dto.getExpiredAt(), DATE_TIME_FORMATTER);
        long seconds = java.time.Duration.between(LocalDateTime.now(), expiredAt).getSeconds();
        return Math.max(seconds, 1L);
    }

    private String buildKey(String paymentId) {
        return KEY_PREFIX + paymentId;
    }

    private String generatePaymentId() {
        return "pay_" + UUID.randomUUID().toString().replace("-", "");
    }
}