package project.yugo.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import project.yugo.auth.entity.enums.OtpType;

import java.time.Duration;
import java.util.Random;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${app.otp.expiry-minutes:5}")
    private long otpExpirationMinutes;

    public void sendOtp(String recipient, OtpType otpType) {
        String code = generateOtp();
        String otpKey = buildKey(recipient, otpType);

        redisTemplate.opsForValue().set(otpKey, code, Duration.ofMinutes(otpExpirationMinutes));
        log.info("✅ OTP stored in Redis - key: {}, value: {}", otpKey, code);

        switch (otpType) {
            case PHONE -> mockSendSms(recipient, code);
            case EMAIL, PASSWORD_RESET -> mockSendEmail(recipient, code);
        }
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
        return String.format("%06d", new Random().nextInt(999999));
    }

    private void mockSendSms(String to, String code) {
        log.info("📲 MOCK SMS to {}: Your OTP is {}", to, code);
    }

    private void mockSendEmail(String to, String code) {
        log.info("📧 MOCK EMAIL to {}: Your OTP is {}", to, code);
    }
}
