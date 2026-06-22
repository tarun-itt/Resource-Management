package com.prm.application.service;

import com.prm.application.dto.CreateUserRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.DuplicateResourceException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Resource;
import com.prm.domain.model.User;
import com.prm.domain.model.enums.ResourceStatus;
import com.prm.domain.model.enums.UserRole;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.ResourceRepository;
import com.prm.domain.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Business logic for user account management performed by the Admin role.
 * Covers Screens 3.4.1 — 3.4.3 from the BRD.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final ResourceRepository employeeRepository;
    private final AllocationRepository allocationRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       ResourceRepository employeeRepository,
                       AllocationRepository allocationRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.allocationRepository = allocationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Create a new user account (Admin only).
     * Enforces unique username and email. Sets forcePasswordChange = true.
     * Wrapped in a transaction so the linked Employee profile is created atomically.
     */
    @Transactional
    public User createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("User", "username", request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }

        UserRole role;
        try {
            role = UserRole.valueOf(request.getRole().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleViolationException("INVALID_ROLE",
                    "Role must be one of: ADMIN, MANAGER, EMPLOYEE");
        }

        User user = new User();
        user.setFullName(request.getFullName());
        user.setEmail(request.getEmail());
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getTemporaryPassword()));
        user.setRole(role);
        user.setActive(true);
        user.setPasswordExpiresAt(LocalDateTime.now()); // force password change on first login
        user.setCreatedAt(LocalDateTime.now());

        User savedUser = userRepository.save(user);

        // Also insert into user_roles table for the new user
        // (handled by UserRoleSpringDataRepository via UserRepositoryAdapter's save path)

        // Auto-create a resource_profile for MANAGER and EMPLOYEE roles
        if (role == UserRole.MANAGER || role == UserRole.EMPLOYEE) {
            Resource employee = new Resource();
            employee.setUserId(savedUser.getUserId());
            employee.setStatus(ResourceStatus.BENCH);
            employee.setActive(true);
            employeeRepository.save(employee);
        }

        return savedUser;
    }

    /**
     * Retrieve all user accounts in the system.
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Retrieve a single user by ID.
     */
    public User getUserById(Integer userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(userId)));
    }

    /**
     * Reset a user's password (Admin action). Forces a password change on next login.
     */
    public void resetPassword(Integer userId, String newTemporaryPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(userId)));

        user.setPasswordHash(passwordEncoder.encode(newTemporaryPassword));
        user.setPasswordExpiresAt(LocalDateTime.now()); // force password change on next login
        userRepository.save(user);
    }

    /**
     * Deactivate a user account (soft delete — sets is_active = false).
     * Cannot deactivate your own account.
     *
     * Side-effects (all atomic):
     * 1. Deactivates the linked Employee profile (if any).
     * 2. Ends all active Allocations for that employee, setting toDate to today.
     */
    @Transactional
    public void deactivateUser(Integer userId, Integer requestingUserId) {
        if (userId.equals(requestingUserId)) {
            throw new BusinessRuleViolationException("SELF_DEACTIVATION",
                    "You cannot deactivate your own account");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(userId)));
        if (!user.isActive()) {
            throw new BusinessRuleViolationException("ALREADY_INACTIVE",
                    "User account is already inactive");
        }
        user.setActive(false);
        userRepository.save(user);

        // Deactivate the linked resource profile and end all active allocations.
        employeeRepository.findById(userId).ifPresent(employee -> {
            if (employee.isActive()) {
                employee.setActive(false);
                employeeRepository.save(employee);

                LocalDate today = LocalDate.now();
                allocationRepository.findActiveByUserId(employee.getUserId())
                        .forEach(allocation -> {
                            allocation.setActive(false);
                            if (allocation.getToDate().isAfter(today)) {
                                allocation.setToDate(today);
                            }
                            allocationRepository.save(allocation);
                        });
            }
        });
    }

    /**
     * Reactivate a previously deactivated user account.
     */
    public void reactivateUser(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", String.valueOf(userId)));
        if (user.isActive()) {
            throw new BusinessRuleViolationException("ALREADY_ACTIVE",
                    "User account is already active");
        }
        user.setActive(true);
        userRepository.save(user);
    }
}
