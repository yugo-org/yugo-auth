package project.yugo.auth.controller;

import jakarta.servlet.http.Cookie;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import project.yugo.auth.dto.request.AuthRequest;
import project.yugo.auth.dto.request.RegisterRequest;
import project.yugo.auth.dto.response.AuthResponse;
import project.yugo.auth.dto.response.UserResponse;
import project.yugo.auth.security.JwtTokenProvider;
import project.yugo.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {
    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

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


    @GetMapping("/status")
    public String getAuthStatus() {
        return "Authentication service is running";
    }

    @PostMapping("/token/refresh")
    public ResponseEntity<AuthResponse> refreshAccessToken(
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = extractRefreshToken(request);
        AuthResponse authResponse = authService.refreshToken(refreshToken);

        // Update the refresh token cookie
        addRefreshTokenCookie(response, authResponse.getRefreshToken());

        return ResponseEntity.ok(authResponse);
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