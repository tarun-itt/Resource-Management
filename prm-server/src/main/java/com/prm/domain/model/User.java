package com.prm.domain.model;

import com.prm.domain.model.enums.UserRole;

import java.time.LocalDateTime;

/**
 * Domain model representing a user account in the PRM system.
 * This is a pure domain object with no persistence annotations.
 */
public class User {

    private Integer userId;
    private String username;
    private String email;
    private String passwordHash;
    private String fullName;
    private UserRole role;
    private Integer departmentId;
    private String designation;
    private boolean active;
    /**
     * Password expiry timestamp.
     * Set to {@code NOW()} on user creation to force a password change on first login.
     * Set to far future (e.g. year 2999) after the user changes their password.
     * A value <= now() means the password is expired and a change is required.
     */
    private LocalDateTime passwordExpiresAt;
    private LocalDateTime createdAt;

    public User() {
    }

    public User(Integer userId, String username, String email, String passwordHash,
                String fullName, UserRole role, Integer departmentId, String designation,
                boolean active, LocalDateTime passwordExpiresAt, LocalDateTime createdAt) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.departmentId = departmentId;
        this.designation = designation;
        this.active = active;
        this.passwordExpiresAt = passwordExpiresAt;
        this.createdAt = createdAt;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Returns true if the password has expired (i.e. a change is required before the user
     * can access protected resources).
     */
    public boolean isPasswordExpired() {
        return passwordExpiresAt != null && !passwordExpiresAt.isAfter(LocalDateTime.now());
    }

    /**
     * @deprecated Alias for {@link #isPasswordExpired()}, kept for API response backward compatibility.
     */
    @Deprecated
    public boolean isForcePasswordChange() {
        return isPasswordExpired();
    }

    public LocalDateTime getPasswordExpiresAt() {
        return passwordExpiresAt;
    }

    public void setPasswordExpiresAt(LocalDateTime passwordExpiresAt) {
        this.passwordExpiresAt = passwordExpiresAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
