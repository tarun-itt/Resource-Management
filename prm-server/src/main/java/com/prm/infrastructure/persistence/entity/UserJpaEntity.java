package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA entity mapped to the "users" database table.
 */
@Entity
@Table(name = "users")
public class UserJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "department_id")
    private Integer departmentId;

    /** Eagerly loaded department for name resolution. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", referencedColumnName = "id", insertable = false, updatable = false)
    private DepartmentJpaEntity department;

    @Column(name = "designation", length = 50)
    private String designation;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    /**
     * Password expiry timestamp. Set to NOW() on creation to force a change.
     * Set to far future after the user changes their password.
     */
    @Column(name = "password_expires_at", nullable = false)
    private LocalDateTime passwordExpiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void setCreationTimestamp() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        // Ensure new users are always forced to change their password on first login
        if (this.passwordExpiresAt == null) {
            this.passwordExpiresAt = LocalDateTime.now();
        }
    }

    /**
     * Eagerly loaded role assignments. A user typically has exactly one role in PRM.
     * Loaded via the user_roles join table.
     */
    @OneToMany(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<UserRoleJpaEntity> userRoles = new ArrayList<>();

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public DepartmentJpaEntity getDepartment() {
        return department;
    }

    public void setDepartment(DepartmentJpaEntity department) {
        this.department = department;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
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

    public List<UserRoleJpaEntity> getUserRoles() {
        return userRoles;
    }

    public void setUserRoles(List<UserRoleJpaEntity> userRoles) {
        this.userRoles = userRoles;
    }
}
