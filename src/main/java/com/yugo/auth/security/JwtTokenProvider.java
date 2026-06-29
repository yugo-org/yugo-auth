package com.yugo.auth.security;

import com.yugo.auth.exception.InvalidInputException;
import com.yugo.auth.exception.InvalidTokenException;
import com.yugo.auth.entity.enums.Role;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class JwtTokenProvider {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration-ms}")
    private long jwtExpirationMs;

    @Value("${app.jwt.refresh-expiration-ms}")
    private long refreshExpirationMs;

    private final StringRedisTemplate redisTemplate;
    private static final String BLACKLIST_PREFIX = "blacklist:";

    public JwtTokenProvider(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    // Generate access token with UUID as subject, phone, role, and optional org_id claim
    public String generateToken(UUID userId, String phone, Role role, UUID orgId) {
        Date currentDate = new Date();
        Date expireDate = new Date(currentDate.getTime() + jwtExpirationMs);

        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("phone", phone)
                .claim("role", role.toString())
                .issuedAt(currentDate)
                .expiration(expireDate);

        if (orgId != null) {
            builder.claim("org_id", orgId.toString());
        }

        return builder.signWith(getSigningKey(), SignatureAlgorithm.HS512).compact();
    }

    public String generateToken(UUID userId, String phone, Role role) {
        return generateToken(userId, phone, role, null);
    }

    // Generate access token from Authentication (assuming principal contains userId and phone)
    public String generateToken(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        return generateToken(userPrincipal.getId(), userPrincipal.getPhone(), userPrincipal.getRole());
    }

    // Generate refresh token — also carries org_id so it can be re-embedded on refresh
    public String generateRefreshToken(UUID userId, String phone, Role role, UUID orgId) {
        Date currentDate = new Date();
        Date expireDate = new Date(currentDate.getTime() + refreshExpirationMs);

        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("phone", phone)
                .claim("role", role.toString())
                .issuedAt(currentDate)
                .expiration(expireDate);

        if (orgId != null) {
            builder.claim("org_id", orgId.toString());
        }

        return builder.signWith(getSigningKey(), SignatureAlgorithm.HS512).compact();
    }

    public String generateRefreshToken(UUID userId, String phone, Role role) {
        return generateRefreshToken(userId, phone, role, null);
    }

    // Generate refresh token from Authentication
    public String generateRefreshToken(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        return generateRefreshToken(userPrincipal.getId(), userPrincipal.getPhone(), userPrincipal.getRole());
    }

    // Validate token
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return !isTokenBlacklisted(token);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    // Get user UUID from JWT
    public UUID getUserIdFromJWT(String token) {
        String subject = parseToken(token).getSubject();
        return UUID.fromString(subject);
    }

    // Get phone from JWT claims
    public String getPhoneFromJWT(String token) {
        return parseToken(token).get("phone", String.class);
    }

    // Parse token and handle exceptions
    public Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new InvalidTokenException("Token has expired");
        } catch (UnsupportedJwtException e) {
            throw new InvalidTokenException("Unsupported JWT token");
        } catch (MalformedJwtException e) {
            throw new InvalidTokenException("Invalid JWT token");
        } catch (JwtException e) {
            throw new InvalidTokenException("Invalid JWT signature");
        } catch (IllegalArgumentException e) {
            throw new InvalidInputException("JWT claims string is empty");
        }
    }

    // Blacklist token
    public void blacklistToken(String token) {
        Claims claims = parseToken(token);
        long ttl = claims.getExpiration().getTime() - System.currentTimeMillis();
        if (ttl > 0) {
            redisTemplate.opsForValue().set(
                    BLACKLIST_PREFIX + token,
                    "true",
                    ttl,
                    TimeUnit.MILLISECONDS
            );
        }
    }

    // Check if token is blacklisted
    public boolean isTokenBlacklisted(String token) {
        try {
            return redisTemplate.hasKey(BLACKLIST_PREFIX + token);
        } catch (Exception e) {
            // If Redis is unavailable, assume token is not blacklisted
            return false;
        }
    }

    // Get signing key from secret
    private SecretKey getSigningKey() {
        if (jwtSecret == null || jwtSecret.isEmpty()) {
            throw new IllegalArgumentException("JWT secret is not set or empty");
        }
        String filteredSecret = jwtSecret.trim();
        byte[] keyBytes = Base64.getDecoder().decode(filteredSecret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public Long getJwtExpirationMs() {
        return jwtExpirationMs;
    }

    public Long getRefreshExpirationMs() {
        return refreshExpirationMs;
    }

    // Extract token from request
    public String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }

    // Get remaining expiration time in ms
    public long getRemainingExpiration(String token) {
        Claims claims = parseToken(token);
        return claims.getExpiration().getTime() - System.currentTimeMillis();
    }

    public String getUserIdFromToken(String bearer) {
        if (bearer == null || !bearer.startsWith("Bearer ")) {
            throw new InvalidInputException("Invalid token format");
        }
        String token = bearer.substring(7);
        Claims claims = parseToken(token);
        return claims.getSubject();
    }
}
