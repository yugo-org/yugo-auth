package com.yugo.auth.controller;

import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.service.CacheService;
import com.yugo.common.constants.ErrorCodes;
import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.dto.auth.UserValidationResponse;
import com.yugo.common.exception.ForbiddenException;
import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import com.yugo.auth.dto.request.AuthRequest;
import com.yugo.auth.dto.request.RegisterRequest;
import com.yugo.auth.dto.response.AuthResponse;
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
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Login, register, token management and user profile")
public class AuthController {
    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheService cacheService;

    @Value("${app.cookie.name:session-id}")
    private String cookieName;

    @Value("${app.cookie.secure:true}")
    private boolean cookieSecure;

    @Value("${app.cookie.domain:}")
    private String cookieDomain;

    @Value("${app.cookie.path:/}")
    private String cookiePath;

    @Value("${app.cookie.http-only:true}")
    private boolean cookieHttpOnly;

    @Value("${app.cookie.same-site:None}")
    private String cookieSameSite;

    @Operation(hidden = true)
    @GetMapping("/ping")
    public ResponseEntity<String> ping() {
        return ResponseEntity.ok("Pong! Auth service is running");
    }

    @Operation(
        summary = "Get current user profile",
        description = "Returns profile of the authenticated user. Requires a valid Bearer token.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User profile returned"),
        @ApiResponse(responseCode = "401", description = "Invalid or expired token", content = @Content)
    })
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @RequestHeader("Authorization") String authHeader) {
        String userId = jwtTokenProvider.getUserIdFromToken(authHeader);
        if (userId == null) {
            throw new AuthenticationCredentialsNotFoundException("Invalid token");
        }
        UserResponse userResponse = authService.getUserById(UUID.fromString(userId));
        return ResponseEntity.ok(userResponse);
    }

    @Operation(
        summary = "Login",
        description = "Authenticate with phone and password. Returns access token and sets HTTP-only refresh token cookie."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Login successful, returns access token + user info"),
        @ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content)
    })
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> authenticateUser(
            @Valid @RequestBody AuthRequest authRequest,
            HttpServletResponse response) {
        AuthResponse authResponse = authService.authenticateUser(authRequest);
        addRefreshTokenCookie(response, authResponse.getRefreshToken());
        return ResponseEntity.ok(authResponse);
    }

    @Operation(
        summary = "Register",
        description = "Create a new user account. OTP verification is required before registration — call `/api/v1/auth/otp/send` first."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "User registered successfully"),
        @ApiResponse(responseCode = "400", description = "Validation error or phone already registered", content = @Content)
    })
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.ok(authService.registerUser(registerRequest));
    }

    @Operation(
        summary = "Logout",
        description = "Invalidates the current session. Clears the refresh token cookie.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "204", description = "Logged out successfully")
    @PostMapping("/logout")
    public ResponseEntity<Void> logoutUser(
            HttpServletRequest request,
            HttpServletResponse response) {
        authService.logout(request);
        clearRefreshTokenCookie(response);
        return ResponseEntity.noContent().build();
    }

    @Operation(hidden = true)
    @GetMapping
    public String getAuthStatus() {
        return "Authentication service is running";
    }

    @Operation(
        summary = "Refresh access token",
        description = "Issues a new access token using the refresh token stored in the HTTP-only cookie. Call this when the access token expires."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "New access token issued"),
        @ApiResponse(responseCode = "401", description = "Refresh token missing or expired", content = @Content)
    })
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refreshAccessToken(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = extractRefreshToken(request);
        AuthResponse authResponse = authService.refreshToken(refreshToken);
        addRefreshTokenCookie(response, authResponse.getRefreshToken());
        return ResponseEntity.ok(authResponse);
    }

    @Operation(hidden = true)
    @GetMapping("/validate")
    public ResponseEntity<UserValidationResponse> validateToken(
            @RequestHeader("Authorization") String token,
            @RequestParam(required = false) List<Role> requiredRoles) {
        return cacheService.get(token)
                .map(ResponseEntity::ok)
                .orElseGet(() -> validateFreshToken(token, requiredRoles));
    }

    private ResponseEntity<UserValidationResponse> validateFreshToken(
            String token, List<Role> requiredRoles) {
        Claims claims = jwtTokenProvider.parseToken(token.replace("Bearer ", ""));
        if (requiredRoles != null && !requiredRoles.isEmpty()) {
            String roleClaim = claims.get("role", String.class);
            if (roleClaim == null || !requiredRoles.contains(Role.valueOf(roleClaim))) {
                throw new ForbiddenException("Access denied", ErrorCodes.ACCESS_DENIED);
            }
        }
        String orgIdStr = claims.get("org_id", String.class);
        UserValidationResponse resp = UserValidationResponse.builder()
                .userId(UUID.fromString(claims.getSubject()))
                .role(claims.get("role", String.class))
                .orgId(orgIdStr != null ? UUID.fromString(orgIdStr) : null)
                .isValid(true)
                .build();
        cacheService.put(token, resp, Duration.ofMinutes(5));
        return ResponseEntity.ok(resp);
    }

    private void addRefreshTokenCookie(HttpServletResponse response, String refreshToken) {
        Cookie cookie = new Cookie(cookieName, refreshToken);
        cookie.setHttpOnly(cookieHttpOnly);
        cookie.setSecure(cookieSecure);
        cookie.setPath(cookiePath);
        cookie.setMaxAge(7 * 24 * 60 * 60);
        cookie.setAttribute("SameSite", cookieSameSite);
        if (cookieDomain != null && !cookieDomain.isBlank()) {
            cookie.setDomain(cookieDomain);
        }
        response.addCookie(cookie);
    }

    private void clearRefreshTokenCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(cookieName, "");
        cookie.setHttpOnly(cookieHttpOnly);
        cookie.setSecure(cookieSecure);
        cookie.setPath(cookiePath);
        cookie.setMaxAge(0);
        cookie.setAttribute("SameSite", cookieSameSite);
        if (cookieDomain != null && !cookieDomain.isBlank()) {
            cookie.setDomain(cookieDomain);
        }
        response.addCookie(cookie);
    }

    @Operation(summary = "Request password reset OTP",
               description = "Sends a PASSWORD_RESET OTP to the registered phone number.")
    @PostMapping("/password/reset-request")
    public ResponseEntity<String> requestPasswordReset(@RequestParam String phone) {
        authService.requestPasswordReset(phone);
        return ResponseEntity.ok("OTP sent to " + phone);
    }

    @Operation(summary = "Reset password",
               description = "Verifies OTP then sets a new password. Requires OTP from /password/reset-request.")
    @PostMapping("/password/reset")
    public ResponseEntity<String> resetPassword(
            @RequestParam String phone,
            @RequestParam String otp,
            @RequestParam String newPassword) {
        authService.resetPassword(phone, otp, newPassword);
        return ResponseEntity.ok("Password reset successful");
    }

    private String extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (cookieName.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        throw new AuthenticationCredentialsNotFoundException("Refresh token not found");
    }
}
