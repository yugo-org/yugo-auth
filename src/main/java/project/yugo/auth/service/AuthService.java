package project.yugo.auth.service;

import org.springframework.util.StringUtils;
import project.yugo.auth.dto.request.AuthRequest;
import project.yugo.auth.dto.request.RegisterRequest;
import project.yugo.auth.dto.response.AuthResponse;
import project.yugo.auth.entity.enums.OtpType;
import project.yugo.auth.entity.enums.Role;
import project.yugo.auth.entity.enums.UserType;
import project.yugo.auth.entity.enums.UserVerificationStatus;
import project.yugo.auth.exception.*;
import project.yugo.auth.repository.*;
import project.yugo.auth.security.*;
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

import project.yugo.auth.dto.response.UserResponse;
import project.yugo.auth.entity.User;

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
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;
    private final OtpService otpService;

    @Transactional
    public AuthResponse authenticateUser(AuthRequest authRequest) {
        User user = userRepository.findByPhone(authRequest.getPhone())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        authRequest.getPhone(),
                        authRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String accessToken = tokenProvider.generateToken(authentication);
        String refreshToken = tokenProvider.generateRefreshToken(authentication);

//        System.out.println("accessToken: " + accessToken + ", refreshToken: " + refreshToken);
        String family = UUID.randomUUID().toString();

        storeRefreshToken(authentication.getName(), refreshToken, family);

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
        // Validate the refresh token
        if (!tokenProvider.validateRefreshToken(refreshToken)) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        // Verify token exists in Redis
        String redisKey = REFRESH_PREFIX + refreshToken;
        String familyKey = FAMILY_PREFIX + refreshToken;
        String storedPhone = redisTemplate.opsForValue().get(redisKey);
        String tokenFamily = redisTemplate.opsForValue().get(familyKey);
        if (storedPhone == null || tokenFamily == null) {
            // Possible reuse attack - invalidate all user tokens
            String phone = tokenProvider.getPhoneFromRefreshToken(refreshToken);
            invalidateAllUserTokens(phone);
            throw new InvalidTokenException("Refresh token has been revoked");
        }

        // Get phone from token and verify it matches Redis
        String tokenPhone = tokenProvider.getPhoneFromJWT(refreshToken);

        if (!tokenPhone.equals(storedPhone)) {
            throw new InvalidTokenException("Token mismatch");
        }

        // Get user details
        User user = userRepository.findByPhone(tokenPhone)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Generate new tokens
        String newAccessToken = tokenProvider.generateToken(tokenPhone);
        String newRefreshToken = tokenProvider.generateRefreshToken(tokenPhone);

        updateRefreshToken(tokenPhone, refreshToken, newRefreshToken);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getJwtExpirationMs())
                .user(mapToUserDto(user))
                .build();
    }

    private void invalidateAllUserTokens(String phone) {
        // Find all refresh tokens for user
        Set<String> userTokens = redisTemplate.keys(REFRESH_PREFIX + "*").stream()
                .filter(key -> phone.equals(redisTemplate.opsForValue().get(key)))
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

        // 4. Create and save user
        User user = User.builder()
                .phone(registerRequest.getPhone())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .fullName(registerRequest.getFullName())
                .role(Role.PASSENGER)
                .userType(registerRequest.getUserType() != null ? registerRequest.getUserType() : UserType.REGULAR)
                .verificationStatus(UserVerificationStatus.PHONE_VERIFIED)
                .build();

        User savedUser = userRepository.save(user);
//        redisTemplate.delete(phoneVerifyKey);
//        log.info("🎉 User registered successfully with phone: {}", phone);
        // Clean up verified state if needed
        return mapToUserDto(savedUser);
    }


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

    @Transactional
    public void logout(HttpServletRequest request) {
        try {
            // Get the current authentication
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            if (authentication == null) {
                throw new InvalidInputException("User is not authenticated");
            }

            // Get username from authentication
            String username = authentication.getName();

            System.out.println("Logging out user: " + username);

            // Invalidate access token
            String accessToken = getCurrentToken(request);
            if (accessToken != null) {
                invalidateToken(accessToken);
            }

            // Remove all refresh tokens for the user from Redis
            String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + username;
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
            redisTemplate.delete(USER_SESSIONS_PREFIX + username);

        } catch (Exception e) {
            log.error("Logout failed", e);
            throw new RequestFailedException("Logout failed: " + e.getMessage());
        }
    }

    private void storeRefreshToken(String phone, String refreshToken, String family) {
        // Store refresh token with family in Redis
        String redisKey = REFRESH_PREFIX + refreshToken;
        String familyKey = FAMILY_PREFIX + refreshToken;
        redisTemplate.opsForValue().set(
                redisKey,
                phone,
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
        String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + phone;
        redisTemplate.opsForSet().add(userRefreshTokensKey, refreshToken);
        redisTemplate.expire(userRefreshTokensKey, tokenProvider.getRefreshExpirationMs(), TimeUnit.MILLISECONDS);
    }

    private boolean isValidRefreshToken(String phone, String refreshToken) {
        String storedToken = redisTemplate.opsForValue().get(REFRESH_PREFIX + phone);
        return refreshToken.equals(storedToken);
    }

    private void updateRefreshToken(String phone, String oldToken, String newToken) {
        String oldRedisKey = REFRESH_PREFIX + oldToken;
        String oldFamilyKey = FAMILY_PREFIX + oldToken;
        redisTemplate.delete(oldRedisKey);
        redisTemplate.delete(oldFamilyKey);

        String newFamily = UUID.randomUUID().toString();
        String newRedisKey = REFRESH_PREFIX + newToken;
        String newFamilyKey = FAMILY_PREFIX + newToken;

        redisTemplate.opsForValue().set(
                newRedisKey,
                phone,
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
        String userRefreshTokensKey = USER_REFRESH_TOKENS_PREFIX + phone;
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
                String username = tokenProvider.getPhoneFromJWT(token);
                String userBlacklistKey = USER_BLACKLIST_PREFIX + username;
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
                .role(user.getRole() != null ? user.getRole().name() : null)
                .userType(user.getUserType() != null ? user.getUserType().name() : null) // Add this line
                .isActive(user.isActive())
                .userVerificationStatus(user.getVerificationStatus())
                .build();
    }
}