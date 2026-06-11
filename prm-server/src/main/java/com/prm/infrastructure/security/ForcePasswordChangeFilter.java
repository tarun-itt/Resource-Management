package com.prm.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

/**
 * Security filter that enforces the forced-password-change gate.
 *
 * If the JWT contains {@code forcePasswordChange=true}, every request is
 * rejected with 403 FORCE_PASSWORD_CHANGE — except the change-password
 * endpoint itself, which must always remain reachable.
 *
 * This filter runs immediately after {@link JwtAuthenticationFilter} so the
 * token is already validated before we inspect its claims.
 */
@Component
public class ForcePasswordChangeFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CHANGE_PASSWORD_PATH = "/api/auth/change-password";

    private final JwtTokenProvider jwtTokenProvider;
    private final ObjectMapper objectMapper;

    public ForcePasswordChangeFilter(JwtTokenProvider jwtTokenProvider,
                                     ObjectMapper objectMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * Skip this filter entirely for the change-password endpoint and login —
     * those must remain accessible regardless of the flag.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.equals(CHANGE_PASSWORD_PATH) || path.equals("/api/auth/login");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length());

            if (jwtTokenProvider.isTokenValid(token)
                    && jwtTokenProvider.extractForcePasswordChange(token)) {

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(objectMapper.writeValueAsString(
                        Map.of("success", false,
                               "errorCode", "FORCE_PASSWORD_CHANGE",
                               "message", "You must change your password before accessing this resource.")));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
