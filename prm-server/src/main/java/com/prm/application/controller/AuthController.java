package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.ChangePasswordRequest;
import com.prm.application.dto.LoginRequest;
import com.prm.application.dto.LoginResponse;
import com.prm.application.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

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
@Tag(name = "Authentication", description = "Login and password management")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Login",
            description = "Authenticate with username and password. Returns a JWT token and user metadata. No token required.")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse loginResponse = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success(loginResponse));
    }

    @Operation(summary = "Change password",
            description = "Change the authenticated user's password. Returns a fresh JWT. Requires authentication.")
    @SecurityRequirement(name = "bearerAuth")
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
