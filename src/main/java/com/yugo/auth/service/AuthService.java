package com.yugo.auth.service;

import com.yugo.common.dto.auth.UserResponse;
import com.yugo.common.enums.KycStatus;
import com.yugo.common.enums.UserType;
import org.springframework.util.StringUtils;
import com.yugo.auth.dto.request.AuthRequest;
import com.yugo.auth.dto.request.RegisterRequest;
import com.yugo.auth.dto.response.AuthResponse;
import com.yugo.auth.entity.enums.OtpType;
import com.yugo.auth.entity.enums.Role;
import com.yugo.auth.exception.*;
import com.yugo.auth.entity.OrgMember;
import com.yugo.auth.repository.*;
import com.yugo.auth.security.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.yugo.auth.entity.User;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final String REFRESH_PREFIX = "refresh:";
    private static final String FAMILY_PREFIX = "family:";
    private static final String USER_REFRESH_TOKENS_PREFIX = "user_refresh_tokens:";
    private static final String USER_SESSIONS_PREFIX = "user_sessions:";
    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final String USER_BLACKLIST_PREFIX = "user_blacklist:";

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserRepository userRepository;
    private final OrgMemberRepository orgMemberRepository;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;
    private final OtpService otpService;

    @Transactional
    public AuthResponse authenticateUser(AuthRequest authRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        authRequest.getPhone(),
                        authRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

        UUID orgId = orgMemberRepository.findByUserIdAndActiveTrue(userPrincipal.getId())
                .map(OrgMember::getOrgId)
                .orElse(null);

        String accessToken = tokenProvider.generateToken(userPrincipal.getId(), userPrincipal.getPhone(), userPrincipal.getRole(), orgId);
        String refreshToken = tokenProvider.generateRefreshToken(userPrincipal.getId(), userPrincipal.getPhone(), userPrincipal.getRole(), orgId);

        String family = UUID.randomUUID().toString();
        storeRefreshToken(userPrincipal.getId().toString(), refreshToken, family);

        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getJwtExpirationMs())
                .user(mapToUserDto(user))
                .build();
    }

    @Transactional
    public AuthResponse refreshToken(String refreshToken) {
        if (!tokenProvider.validateToken(refreshToken)) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        UUID userId = tokenProvider.getUserIdFromJWT(refreshToken);
        String phone = tokenProvider.getPhoneFromJWT(refreshToken);

        String redisKey = REFRESH_PREFIX + refreshToken;
        String familyKey = FAMILY_PREFIX + refreshToken;
        String storedUserId = redisTemplate.opsForValue().get(redisKey);
        String tokenFamily = redisTemplate.opsForValue().get(familyKey);

        if (storedUserId == null || tokenFamily == null) {
            invalidateAllUserTokens(userId.toString());
            throw new InvalidTokenException("Refresh token has been revoked");
        }

        if (!userId.toString().equals(storedUserId)) {
            throw new InvalidTokenException("Token mismatch");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        UUID orgId = null;
        try {
            String orgIdStr = tokenProvider.parseToken(refreshToken).get("org_id", String.class);
            if (orgIdStr != null) orgId = UUID.fromString(orgIdStr);
        } catch (Exception ignored) {}

        String newAccessToken = tokenProvider.generateToken(userId, phone, user.getRole(), orgId);
        String newRefreshToken = tokenProvider.generateRefreshToken(userId, phone, user.getRole(), orgId);

        updateRefreshToken(userId.toString(), refreshToken, newRefreshToken);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getJwtExpirationMs())
                .user(mapToUserDto(user))
                .build();
    }

    private void invalidateAllUserTokens(String userId) {
        // Find all refresh tokens for user
        Set<String> userTokens = redisTemplate.keys(REFRESH_PREFIX + "*").stream()
                .filter(key -> userId.equals(redisTemplate.opsForValue().get(key)))
                .collect(Collectors.toSet());

        // Delete all tokens and their families
        userTokens.forEach(token -> {
            redisTemplate.delete(token);
            redisTemplate.delete(FAMILY_PREFIX + token.substring(REFRESH_PREFIX.length()));
        });
    }

    @Transactional
    public UserResponse registerUser(RegisterRequest registerRequest) {
        //mocking phone verification check
//        String phone = registerRequest.getPhone();
//        System.out.println(phone);
//        String phoneVerifyKey = "verified:PHONE:" + phone;
//        System.out.println(phoneVerifyKey);

//        log.info("🔐 Checking if phone number is verified - key: {}", phoneVerifyKey);
//        String isVerified = redisTemplate.opsForValue().get(phoneVerifyKey);
//        log.info("📊 Phone verification status: {}", isVerified);
//
//        if (isVerified == null || !isVerified.equals("true")) {
//            throw new InvalidInputException("Phone number must be verified before registration.");
//        }
        // 1. Basic validation
        if (registerRequest.getFullName() == null || registerRequest.getFullName().isEmpty()) {
            throw new InvalidInputException("Full name is required");
        }
        if (registerRequest.getPhone() == null || registerRequest.getPhone().isEmpty()) {
            throw new InvalidInputException("Phone number is required");
        }
        if (registerRequest.getPassword() == null || registerRequest.getPassword().isEmpty()) {
            throw new InvalidInputException("Password is required");
        }
        if (registerRequest.getPassword().length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters long");
        }
        //        if (registerRequest.getOtpCode() == null || registerRequest.getOtpCode().isEmpty()) {
//            throw new InvalidInputException("OTP code is required for registration");
//        }

        // 2. Check if user already exists
        if (userRepository.existsByPhone(registerRequest.getPhone())) {
            throw new DuplicateResourceException("Phone number already registered");
        }

        //        // 3. OTP verification
//        boolean verified = otpService.verifyOtp(registerRequest.getPhone(), registerRequest.getOtpCode(), OtpType.PHONE);
//        if (!verified) {
//            throw new InvalidTokenException("Invalid or expired OTP");
//        }

        // 3. Create and save user
        boolean phoneVerified = isPhoneVerified(registerRequest.getPhone());

        User user = User.builder()
                .phone(registerRequest.getPhone())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .fullName(registerRequest.getFullName())
                .role(Role.PASSENGER)
                // Always REGULAR at signup. A concession (STUDENT/SENIOR/DISABLED) carries a
                // fare discount, so it may only be granted by an approved verification —
                // otherwise anyone could self-declare one and ride cheap forever.
                .userType(UserType.REGULAR)
                .active(true)
                .phoneVerified(phoneVerified)
                .emailVerified(false)
                .kycStatus(KycStatus.NOT_SUBMITTED)
                .build();

        User savedUser = userRepository.save(user);
        return mapToUserDto(savedUser);
    }

    // ... (other methods like sendOtp, verifyOtp remain unchanged)

    // Method to send OTP (delegates to OtpService)
    public void sendOtp(String recipient, OtpType otpType) {
        if (recipient == null || recipient.isEmpty()) {
            throw new InvalidInputException("Recipient cannot be empty");
        }
        otpService.sendOtp(recipient, otpType);
    }

    // Method to verify OTP (delegates to OtpService)
    public boolean verifyOtp(String recipient, String code, OtpType otpType) {
        if (recipient == null || recipient.isEmpty() || code == null || code.isEmpty()) {
            throw new InvalidInputException("Recipient and code must be provided");
        }
        return otpService.verifyOtp(recipient, code, otpType);
    }

    public void requestPasswordReset(String phone) {
        userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with that phone number"));
        otpService.sendOtp(phone, OtpType.PASSWORD_RESET);
    }

    @Transactional
    public void resetPassword(String phone, String otpCode, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new InvalidInputException("Password must be at least 6 characters");
        }
        boolean valid = otpService.verifyOtp(phone, otpCode, OtpType.PASSWORD_RESET);
        if (!valid) {
            throw new InvalidTokenException("Invalid or expired OTP");
        }
        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("No account found with that phone number"));
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public void logout(HttpServletRequest request) {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            if (authentication == null) {
                throw new InvalidInputException("User is not authenticated");
            }

            // Get user ID from authentication
            UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
            String userId = userPrincipal.getId().toString();

            // Invalidate access token
            String accessToken = getCurrentToken(request);
            if (accessToken != null) {
                invalidateToken(accessToken);
            }

            // Remove all refresh tokens for the user from Redis
            String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + userId;
            Set<String> refreshTokens = redisTemplate.opsForSet().members(userRefreshTokensKey);
            if (refreshTokens != null) {
                for (String refreshToken : refreshTokens) {
                    redisTemplate.delete(REFRESH_PREFIX + refreshToken);
                    redisTemplate.delete(FAMILY_PREFIX + refreshToken);
                }
                redisTemplate.delete(userRefreshTokensKey);
            }

            // Clear security context
            SecurityContextHolder.clearContext();

            // Clear user sessions
            redisTemplate.delete(USER_SESSIONS_PREFIX + userId);

        } catch (Exception e) {
            log.error("Logout failed", e);
            throw new RequestFailedException("Logout failed: " + e.getMessage());
        }
    }

    @Transactional
    public void changeUserActivateStatus(UUID userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (active == (user.isActive())) {
            throw new InvalidInputException("User is already " + (active ? "active" : "inactive"));
        }
        user.setActive(active);

        userRepository.save(user);
    }

    private void storeRefreshToken(String userId, String refreshToken, String family) {
        // Store refresh token with family in Redis
        String redisKey = REFRESH_PREFIX + refreshToken;
        String familyKey = FAMILY_PREFIX + refreshToken;
        redisTemplate.opsForValue().set(
                redisKey,
                userId,
                tokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        redisTemplate.opsForValue().set(
                familyKey,
                family,
                tokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        // Add refresh token to user's set for easy invalidation
        String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + userId;
        redisTemplate.opsForSet().add(userRefreshTokensKey, refreshToken);
        redisTemplate.expire(userRefreshTokensKey, tokenProvider.getRefreshExpirationMs(), TimeUnit.MILLISECONDS);
    }

    private void updateRefreshToken(String userId, String oldToken, String newToken) {
        String oldRedisKey = REFRESH_PREFIX + oldToken;
        String oldFamilyKey = FAMILY_PREFIX + oldToken;
        redisTemplate.delete(oldRedisKey);
        redisTemplate.delete(oldFamilyKey);

        String newFamily = UUID.randomUUID().toString();
        String newRedisKey = REFRESH_PREFIX + newToken;
        String newFamilyKey = FAMILY_PREFIX + newToken;

        redisTemplate.opsForValue().set(
                newRedisKey,
                userId,
                tokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );
        redisTemplate.opsForValue().set(
                newFamilyKey,
                newFamily,
                tokenProvider.getRefreshExpirationMs(),
                TimeUnit.MILLISECONDS
        );

        // Update user's set of refresh tokens
        String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + userId;
        redisTemplate.opsForSet().remove(userRefreshTokensKey, oldToken);
        redisTemplate.opsForSet().add(userRefreshTokensKey, newToken);
        redisTemplate.expire(userRefreshTokensKey, tokenProvider.getRefreshExpirationMs(), TimeUnit.MILLISECONDS);
    }

    private void invalidateToken(String token) {
        try {
            long expiration = tokenProvider.getRefreshExpirationMs();
            if (expiration > 0) {
                String blacklistKey = BLACKLIST_PREFIX + token;
                redisTemplate.opsForValue().set(blacklistKey, "true", expiration, TimeUnit.MILLISECONDS);

                // Add to user's blacklisted tokens
                UUID userId = tokenProvider.getUserIdFromJWT(token);
                String userBlacklistKey = USER_BLACKLIST_PREFIX + userId;
                redisTemplate.opsForSet().add(userBlacklistKey, token);
                redisTemplate.expire(userBlacklistKey, expiration, TimeUnit.MILLISECONDS);
            }
        } catch (Exception e) {
            log.error("Token invalidation failed", e);
            throw new RequestFailedException("Token invalidation failed: " + e.getMessage());
        }
    }

    private String getCurrentToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    private UserResponse mapToUserDto(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .phone(user.getPhone())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .avatarUrl(user.getAvatarUrl())
                .role(user.getRole() != null ? user.getRole().name() : null)
                .userType(user.getUserType() != null ? user.getUserType().name() : null)
                .phoneVerified(user.isPhoneVerified())
                .emailVerified(user.isEmailVerified())
                .kycStatus(user.getKycStatus() != null ? user.getKycStatus().name() : null)
                .isActive(user.isActive())
                .failedVerificationAttempts(user.getFailedVerificationAttempts())
                .verificationLockUntil(user.getVerificationLockUntil())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    private boolean isPhoneVerified(String phone) {
        String verifiedKey = "verified:PHONE:" + phone;
        return "true".equals(redisTemplate.opsForValue().get(verifiedKey));
    }

    public boolean isUserActive(UUID userId) {
        return userRepository.findById(userId)
                .map(User::isActive)  // Adjust based on your user entity
                .orElse(false);
    }

    public UserType getUserTypeFor(UUID userId) {
        return userRepository.findById(userId)
                .map(User::getUserType)  // Adjust based on your user entity
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }


    public UserResponse getUserById(UUID uuid) {
        User user = userRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return mapToUserDto(user);
    }
}
