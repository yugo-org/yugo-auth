package com.yugo.auth.controller;

import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.service.CacheService;
import com.yugo.common.constants.ErrorCodes;
import com.yugo.common.dto.auth.UserValidationResponse;
import com.yugo.common.exception.ForbiddenException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import com.yugo.auth.dto.request.AuthRequest;
import com.yugo.auth.dto.request.RegisterRequest;
import com.yugo.auth.dto.response.AuthResponse;
import com.yugo.auth.dto.response.UserResponse;
import com.yugo.auth.security.JwtTokenProvider;
import com.yugo.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheService cacheService;

    private final JwtTokenProvider tokenProvider;

    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("Pong! Auth service is running");
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @RequestHeader("Authorization") String authHeader) {
        // Extract user ID from JWT token - don't remove "Bearer " here since getUserIdFromToken expects it
        String userId = jwtTokenProvider.getUserIdFromToken(authHeader);
        if (userId == null) {
            throw new AuthenticationCredentialsNotFoundException("Invalid token");
        }

        // Fetch user details
        UserResponse userResponse = authService.getUserById(UUID.fromString(userId));
        return ResponseEntity.ok(userResponse);
    }



    @PostMapping("/login")
    public ResponseEntity<AuthResponse> authenticateUser(
            @Valid @RequestBody AuthRequest authRequest,
            HttpServletResponse response) {
        AuthResponse authResponse = authService.authenticateUser(authRequest);

        // Only include essential data in response body
        AuthResponse sanitizedResponse = AuthResponse.builder()
                .accessToken(authResponse.getAccessToken())
                .refreshToken(authResponse.getRefreshToken())
                .tokenType(authResponse.getTokenType())
                .expiresIn(authResponse.getExpiresIn())
                .user(authResponse.getUser())
                .build();

        // Add refresh token as HTTP-only cookie
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        return ResponseEntity.ok(sanitizedResponse);
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.registerUser(registerRequest));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logoutUser(
            HttpServletRequest request,
            HttpServletResponse response) {
        authService.logout(request);
        clearRefreshTokenCookie(response);
        return ResponseEntity.noContent().build();
    }
//    @PostMapping("/send-otp")
//    public ResponseEntity<?> sendOtp(@RequestBody OtpRequest request) {
//        String userKey = "otp:" + request.getUserId();
//
//        boolean allowed = rateLimiterService.isAllowed(userKey, 3, Duration.ofMinutes(10));
//
//        if (!allowed) {
//            long retryAfter = rateLimiterService.getRemainingTTL(userKey);
//            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
//                    .body("Too many OTP requests. Try again in " + retryAfter + " seconds.");
//        }
//
//        otpService.sendOtpToUser(request);
//        return ResponseEntity.ok("OTP sent successfully.");
//    }


    @GetMapping
    public String getAuthStatus() {
        return "Authentication service is running";
    }

    @PostMapping("/refresh-token")
    public ResponseEntity<AuthResponse> refreshAccessToken(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = extractRefreshToken(request);
        AuthResponse authResponse = authService.refreshToken(refreshToken);

        // Update the refresh token cookie
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        return ResponseEntity.ok(authResponse);
    }
    @GetMapping("/validate")
    public ResponseEntity<UserValidationResponse> validateToken(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false) List<Role> requiredRoles) {

        // 1. Validate with cache
        return cacheService.get(token)
                .map(ResponseEntity::ok)
                .orElseGet(() -> validateFreshToken(token, requiredRoles));
    }



    private ResponseEntity<UserValidationResponse> validateFreshToken(
            String token, List<Role> requiredRoles) {

        // 2. Verify JWT
        Claims claims = jwtTokenProvider.parseToken(token.replace("Bearer ", ""));

        // 3. Check roles


        if (requiredRoles != null && !requiredRoles.isEmpty()) {
            String roleClaim = claims.get("role", String.class);
            if (roleClaim == null || !requiredRoles.contains(Role.valueOf(roleClaim))) {
                throw new ForbiddenException("Access denied", ErrorCodes.ACCESS_DENIED);
            }
        }



        // 4. Build response
        UserValidationResponse response = UserValidationResponse.builder()
                .userId(UUID.fromString(claims.getSubject()))
                .role(claims.get("role", String.class))
                .isValid(true)
                .build();

        // 5. Cache for 5 minutes
        cacheService.put(token, response, Duration.ofMinutes(5));

        return ResponseEntity.ok(response);
    }


    private void addRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie("refreshToken", refreshToken);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/"); // Allow access from all paths
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7 days
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("refreshToken", "");
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    private String extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("refreshToken".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        throw new AuthenticationCredentialsNotFoundException("Refresh token not found");
    }
}