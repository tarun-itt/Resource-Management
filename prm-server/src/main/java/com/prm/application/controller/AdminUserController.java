package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.CreateUserRequest;
import com.prm.application.dto.ResetPasswordRequest;
import com.prm.application.service.UserService;
import com.prm.domain.model.User;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin REST endpoints for managing user accounts.
 *
 * POST   /api/admin/users                        → Create user
 * GET    /api/admin/users                        → List all users
 * GET    /api/admin/users/{userId}               → Get single user
 * PUT    /api/admin/users/{userId}/reset-password → Reset password
 * PUT    /api/admin/users/{userId}/deactivate     → Deactivate user
 * PUT    /api/admin/users/{userId}/reactivate     → Reactivate user
 */
@Tag(name = "Admin – Users", description = "Manage user accounts (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "Create user account", description = "Screen 3.4.1 — Create a new user account with a temporary password.")
    @PostMapping
    public ResponseEntity<ApiResponse<User>> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        User created = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User account created successfully", created));
    }

    @Operation(summary = "List all users", description = "Screen 3.4.2 — Retrieve all user accounts.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<User>>> getAllUsers() {
        List<User> users = userService.getAllUsers();
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @Operation(summary = "Get user by ID", description = "Retrieve a single user account by their ID.")
    @GetMapping("/{userId}")
    public ResponseEntity<ApiResponse<User>> getUserById(@PathVariable Integer userId) {
        User user = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @Operation(summary = "Reset user password", description = "Screen 3.4.3 — Set a new temporary password and force change on next login.")
    @PutMapping("/{userId}/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @PathVariable Integer userId,
            @Valid @RequestBody ResetPasswordRequest request) {

        userService.resetPassword(userId, request.getNewTemporaryPassword());
        return ResponseEntity.ok(ApiResponse.success("Password reset successfully"));
    }

    @Operation(summary = "Deactivate user", description = "Soft-delete a user account. Cannot deactivate your own account.")
    @PutMapping("/{userId}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateUser(
            @PathVariable Integer userId,
            Authentication authentication) {

        Integer requestingUserId = (Integer) authentication.getCredentials();
        userService.deactivateUser(userId, requestingUserId);
        return ResponseEntity.ok(ApiResponse.success("User account deactivated"));
    }

    @Operation(summary = "Reactivate user", description = "Reactivate a previously deactivated user account.")
    @PutMapping("/{userId}/reactivate")
    public ResponseEntity<ApiResponse<Void>> reactivateUser(@PathVariable Integer userId) {
        userService.reactivateUser(userId);
        return ResponseEntity.ok(ApiResponse.success("User account reactivated"));
    }
}
