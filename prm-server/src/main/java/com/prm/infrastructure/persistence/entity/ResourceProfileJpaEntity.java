package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity mapped to the "resource_profiles" table.
 * Contains resource-specific data for users with the EMPLOYEE role.
 * Replaces the old "employees" table — identity fields (name, email,
 * department, designation) now live on the "users" table.
 */
@Entity
@Table(name = "resource_profiles")
public class ResourceProfileJpaEntity {

    @Id
    @Column(name = "user_id", nullable = false)
    private Integer userId;

    /** Eagerly loaded user record — provides fullName, email, department, designation, isActive. */
    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id", insertable = false, updatable = false)
    private UserJpaEntity user;

    @Column(name = "manager_id")
    private Integer managerId;

    @Column(name = "availability_status", nullable = false, length = 20)
    private String availabilityStatus = "BENCH";

    @Column(name = "availability_updated_at")
    private LocalDateTime availabilityUpdatedAt;

    @Column(name = "timesheet_frozen", nullable = false)
    private Boolean timesheetFrozen = false;

    @Column(name = "frozen_at")
    private LocalDateTime frozenAt;

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public UserJpaEntity getUser() {
        return user;
    }

    public void setUser(UserJpaEntity user) {
        this.user = user;
    }

    public Integer getManagerId() {
        return managerId;
    }

    public void setManagerId(Integer managerId) {
        this.managerId = managerId;
    }

    public String getAvailabilityStatus() {
        return availabilityStatus;
    }

    public void setAvailabilityStatus(String availabilityStatus) {
        this.availabilityStatus = availabilityStatus;
    }

    public LocalDateTime getAvailabilityUpdatedAt() {
        return availabilityUpdatedAt;
    }

    public void setAvailabilityUpdatedAt(LocalDateTime availabilityUpdatedAt) {
        this.availabilityUpdatedAt = availabilityUpdatedAt;
    }

    public Boolean getTimesheetFrozen() {
        return timesheetFrozen;
    }

    public void setTimesheetFrozen(Boolean timesheetFrozen) {
        this.timesheetFrozen = timesheetFrozen;
    }

    public LocalDateTime getFrozenAt() {
        return frozenAt;
    }

    public void setFrozenAt(LocalDateTime frozenAt) {
        this.frozenAt = frozenAt;
    }
}
