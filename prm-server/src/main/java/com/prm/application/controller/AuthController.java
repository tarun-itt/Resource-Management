package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.ChangePasswordRequest;
import com.prm.application.dto.LoginRequest;
import com.prm.application.dto.LoginResponse;
import com.prm.application.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for authentication.
 *
 * POST /api/auth/login               → Login (public)
 * POST /api/auth/change-password     → Change password (authenticated)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Screen 1.1 — Login.
     * Accepts username + password, returns JWT and user metadata.
     * Public endpoint (no authentication required).
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse loginResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(loginResponse));
    }

    /**
     * Screen 1.2 — Forced Password Change.
     * The currently authenticated user changes their own password.
     * Returns a fresh, unrestricted JWT so the client can continue without a separate re-login.
     */
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<LoginResponse>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        // The JwtAuthenticationFilter stores userId as the credential
        Integer userId = (Integer) authentication.getCredentials();
        LoginResponse loginResponse = authService.changePassword(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully. Use the returned token for subsequent requests.", loginResponse));
    }
}
