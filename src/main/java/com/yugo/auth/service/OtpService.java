package com.yugo.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import com.yugo.auth.entity.enums.OtpType;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${app.otp.expiry-minutes:5}")
    private long otpExpirationMinutes;

    // Testing channel: post OTPs to a Discord webhook. Unset -> falls back to logging.
    @Value("${app.otp.discord-webhook:}")
    private String discordWebhook;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    public void sendOtp(String recipient, OtpType otpType) {
        String code = generateOtp();
        String otpKey = buildKey(recipient, otpType);

        redisTemplate.opsForValue().set(otpKey, code, Duration.ofMinutes(otpExpirationMinutes));
        deliver(recipient, code, otpType);
    }

    public boolean verifyOtp(String recipient, String code, OtpType otpType) {
        String otpKey = buildKey(recipient, otpType);
        String storedCode = redisTemplate.opsForValue().get(otpKey);
        log.info("🔍 Verifying OTP - key: {}, input: {}, stored: {}", otpKey, code, storedCode);

        if (storedCode != null && storedCode.equals(code)) {
            redisTemplate.delete(otpKey);
            String verifiedKey = "verified:" + otpType.name() + ":" + recipient;
            System.out.println("Setting verified key: " + verifiedKey);
            redisTemplate.opsForValue().set(verifiedKey, "true"); // set value
            redisTemplate.expire(verifiedKey, Duration.ofMinutes(10)); // explicitly set TTL

            Long ttl = redisTemplate.getExpire(verifiedKey, TimeUnit.SECONDS);
            log.info("✅ OTP verified - key: {}, TTL set: {} seconds", verifiedKey, ttl);
            return true;
        }

        log.warn("❌ OTP verification failed - key: {}, input: {}", otpKey, code);
        return false;
    }

    public void resendOtp(String recipient, OtpType otpType) {
        log.info("🔄 Resending OTP for {} to {}", otpType, recipient);
        sendOtp(recipient, otpType);
    }

    private String buildKey(String recipient, OtpType otpType) {
        return "otp:" + otpType.name() + ":" + recipient;
    }

    private String generateOtp() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    /** Deliver the OTP to the Discord test channel; log-only if no webhook is configured. */
    private void deliver(String to, String code, OtpType otpType) {
        String channel = (otpType == OtpType.EMAIL || otpType == OtpType.PASSWORD_RESET) ? "Email" : "Phone";
        String text = String.format(
                "**Yugo OTP**%nPurpose: %s%n%s: `%s`%nCode: **%s**%nValid: %d min",
                otpType, channel, to, code, otpExpirationMinutes);
        if (discordWebhook == null || discordWebhook.isBlank()) {
            log.info("📲 OTP for {} [{}]: {} (no delivery channel configured)", to, otpType, code);
            return;
        }
        try {
            String body = "{\"content\":\"" + jsonEscape(text) + "\"}";
            HttpResponse<Void> res = HTTP.send(
                    HttpRequest.newBuilder(URI.create(discordWebhook))
                            .header("Content-Type", "application/json")
                            .timeout(Duration.ofSeconds(8))
                            .POST(HttpRequest.BodyPublishers.ofString(body))
                            .build(),
                    HttpResponse.BodyHandlers.discarding());
            if (res.statusCode() >= 300) {
                log.warn("Discord OTP webhook returned {}", res.statusCode());
            }
        } catch (Exception e) {
            log.warn("Discord OTP send failed for {}: {}", to, e.getMessage());
        }
    }

    private static String jsonEscape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
