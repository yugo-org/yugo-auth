package com.yugo.auth.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/** Service-to-service endpoints require the shared X-Internal-Secret header. */
@Component
public class InternalApiFilter extends OncePerRequestFilter {

    private static final List<String> INTERNAL_PATHS = List.of(
            "/internal/**",
            "/api/v1/users/ids",
            "/api/v1/users/*/type"
    );
    private static final AntPathMatcher MATCHER = new AntPathMatcher();

    @Value("${internal.api.secret}")
    private String internalSecret;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        boolean internal = INTERNAL_PATHS.stream()
                .anyMatch(p -> MATCHER.match(p, request.getServletPath()));

        if (internal) {
            String provided = request.getHeader("X-Internal-Secret");
            if (internalSecret.isBlank() || provided == null || !MessageDigest.isEqual(
                    internalSecret.getBytes(StandardCharsets.UTF_8),
                    provided.getBytes(StandardCharsets.UTF_8))) {
                response.setStatus(HttpStatus.FORBIDDEN.value());
                return;
            }
        }

        chain.doFilter(request, response);
    }
}
