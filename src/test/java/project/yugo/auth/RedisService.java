// src/test/java/project/yugo/auth/RedisService.java
package project.yugo.auth;

public interface RedisService {
    void save(String key, String value);
    String get(String key);
}