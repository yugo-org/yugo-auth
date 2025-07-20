package com.yugo.auth.service;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.yugo.common.dto.auth.UserValidationResponse;
import java.time.Duration;
import java.util.Optional;

@Service
public class CacheService {
    private final RedisTemplate<String, Object> redisTemplate;

    public CacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Cacheable(value = "tokenCache", key = "#token")
    public Optional<UserValidationResponse> get(String token) {
        return Optional.ofNullable(
                (UserValidationResponse) redisTemplate.opsForValue().get("auth:" + token)
        );
    }

    public void put(String token, UserValidationResponse response, Duration ttl) {
        redisTemplate.opsForValue().set(
                "auth:" + token,
                response,
                ttl
        );
    }
}