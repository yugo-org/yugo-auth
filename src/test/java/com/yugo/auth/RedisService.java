// src/test/java/project/yugo/auth/RedisService.java
package com.yugo.auth;

public interface RedisService {
    void save(String key, String value);
    String get(String key);
}