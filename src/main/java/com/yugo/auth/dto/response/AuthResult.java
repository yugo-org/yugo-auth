package com.yugo.auth.dto.response;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AuthResult {
    AuthResponse response;
    String refreshToken;
}
