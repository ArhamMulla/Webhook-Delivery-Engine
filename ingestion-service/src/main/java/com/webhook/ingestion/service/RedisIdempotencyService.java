package com.webhook.ingestion.service;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.UUID;

@Service
public class RedisIdempotencyService {

    private static final String PROCESSING = "PROCESSING";

    private static final Duration IDEMPOTENCY_TTL =
            Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;

    public RedisIdempotencyService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String reserveOrGet(UUID tenantId, String idempotencyKey) {

        String redisKey = buildKey(tenantId, idempotencyKey);

        Boolean reserved = redisTemplate.opsForValue()
                .setIfAbsent(redisKey, PROCESSING, IDEMPOTENCY_TTL);

        if (Boolean.TRUE.equals(reserved)) {
            return null;
        }

        String existingValue = redisTemplate.opsForValue().get(redisKey);

        if (existingValue == null || PROCESSING.equals(existingValue)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This idempotency key is already being processed. Retry shortly."
            );
        }

        return existingValue;
    }

    public void markCompleted(
            UUID tenantId,
            String idempotencyKey,
            UUID eventId
    ) {
        redisTemplate.opsForValue().set(
                buildKey(tenantId, idempotencyKey),
                eventId.toString(),
                IDEMPOTENCY_TTL
        );
    }

    public void release(UUID tenantId, String idempotencyKey) {
        redisTemplate.delete(buildKey(tenantId, idempotencyKey));
    }

    private String buildKey(UUID tenantId, String idempotencyKey) {
        return "idempotency:tenant:" + tenantId + ":" + idempotencyKey;
    }
}