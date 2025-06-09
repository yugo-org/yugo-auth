package project.yugo.auth;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

@TestConfiguration
@Profile("test")
public class MockExternalConfig {

    @Bean
    public SmsSender smsSender() {
        return (to, msg) -> System.out.println("Mock SMS sent to " + to + ": " + msg);
    }

    @Bean
    public RedisService redisService() {
        return new RedisService() {
            @Override
            public void save(String key, String value) {
                System.out.println("Mock Redis save: " + key + " -> " + value);
            }

            @Override
            public String get(String key) {
                System.out.println("Mock Redis get: " + key);
                return "mock-value";
            }
        };
    }

    @Bean
    public S3Client s3Client() {
        return new S3Client() {
            @Override
            public void upload(String bucket, String key, byte[] data) {
                System.out.println("Mock S3 upload to bucket " + bucket + " with key " + key);
            }

            @Override
            public byte[] download(String bucket, String key) {
                System.out.println("Mock S3 download from bucket " + bucket + " with key " + key);
                return new byte[0];
            }
        };
    }
}