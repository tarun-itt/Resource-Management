package com.prm.application.service;

import com.prm.application.dto.ChangePasswordRequest;
import com.prm.application.dto.LoginRequest;
import com.prm.application.dto.LoginResponse;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.User;
import com.prm.domain.repository.UserRepository;
import com.prm.infrastructure.security.JwtTokenProvider;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Handles authentication and password management.
 * Covers login (Screen 1.1) and forced password change (Screen 1.2).
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Authenticate a user and return a JWT token.
     * Returns the forcePasswordChange flag so the client can redirect appropriately.
     */
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessRuleViolationException(
                        "INVALID_CREDENTIALS", "Invalid username or password"));

        if (!user.isActive()) {
            throw new BusinessRuleViolationException("ACCOUNT_INACTIVE",
                    "Your account has been deactivated. Please contact an Administrator.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.debug("[AUTH DEBUG] Login failed for '{}'. Received password length={}. Stored hash='{}'",
                    request.getUsername(),
                    request.getPassword().length(),
                    user.getPasswordHash());
            throw new BusinessRuleViolationException("INVALID_CREDENTIALS",
                    "Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(
                user.getUserId(), user.getUsername(), user.getRole().name(),
                user.isPasswordExpired());

        return new LoginResponse(
                token,
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole().name(),
                user.isPasswordExpired());
    }

    /**
     * Change a user's password.
     * Clears the force_password_change flag on success and returns a fresh,
     * unrestricted JWT so the client can continue without a separate re-login.
     */
    public LoginResponse changePassword(Integer userId, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessRuleViolationException("PASSWORD_MISMATCH",
                    "New password and confirm password do not match");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(userId)));

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        // Set password_expires_at far into the future so the user is not forced to change again.
        user.setPasswordExpiresAt(LocalDateTime.now().plusYears(100));
        userRepository.save(user);

        String freshToken = jwtTokenProvider.generateToken(
                user.getUserId(), user.getUsername(), user.getRole().name(), false);
        return new LoginResponse(freshToken, user.getUserId(), user.getUsername(),
                user.getFullName(), user.getRole().name(), false);
    }
}
