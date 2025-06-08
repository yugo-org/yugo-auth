package project.yugo.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class RateLimiterService {

    private final RedisTemplate<String, String> redisTemplate;

    public boolean isAllowed(String key, int limit, Duration window) {
        String redisKey = "rate:" + key;
        Long currentCount = redisTemplate.opsForValue().increment(redisKey);

        if (currentCount == null) return false;

        if (currentCount == 1) {
            redisTemplate.expire(redisKey, window);
        }

        return currentCount <= limit;
    }

    public long getRemainingTTL(String key) {
        String redisKey = "rate:" + key;
        return redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
    }

    public void resetLimit(String key) {
        redisTemplate.delete("rate:" + key);
    }
}
