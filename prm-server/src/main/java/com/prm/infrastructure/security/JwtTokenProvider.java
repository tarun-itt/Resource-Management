package com.prm.infrastructure.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Handles JWT token creation and validation.
 * Each method performs exactly one responsibility:
 * generating, parsing, or extracting a specific claim.
 */
@Component
public class JwtTokenProvider {

    private final SecretKey signingKey;
    private final long tokenExpirationMillis;

    public JwtTokenProvider(
            @Value("${prm.security.jwt.secret-key}") String secretKeyString,
            @Value("${prm.security.jwt.expiration-ms}") long tokenExpirationMillis) {
        this.signingKey = Keys.hmacShaKeyFor(secretKeyString.getBytes(StandardCharsets.UTF_8));
        this.tokenExpirationMillis = tokenExpirationMillis;
    }

    /**
     * Generate a JWT token for an authenticated user.
     * The forcePasswordChange claim is embedded so the server can enforce
     * the password-change gate without a database round-trip on every request.
     */
    public String generateToken(Integer userId, String username, String role,
                                boolean forcePasswordChange) {
        Date issuedAt = new Date();
        Date expiration = new Date(issuedAt.getTime() + tokenExpirationMillis);

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .claim("forcePasswordChange", forcePasswordChange)
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    /**
     * Extract the username (subject) from a valid JWT token.
     */
    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    /**
     * Extract the user ID from a valid JWT token.
     */
    public Integer extractUserId(String token) {
        return parseClaims(token).get("userId", Integer.class);
    }

    /**
     * Extract the role from a valid JWT token.
     */
    public String extractRole(String token) {
        return parseClaims(token).get("role", String.class);
    }

    /**
     * Extract the forcePasswordChange flag from a valid JWT token.
     */
    public boolean extractForcePasswordChange(String token) {
        Boolean value = parseClaims(token).get("forcePasswordChange", Boolean.class);
        return Boolean.TRUE.equals(value);
    }

    /**
     * Check whether the token is still valid (not expired, correctly signed).
     */
    public boolean isTokenValid(String token) {
        try {
            Claims claims = parseClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (Exception tokenValidationException) {
            return false;
        }
    }

    /**
     * Parse and verify the JWT claims using the signing key.
     */
    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
