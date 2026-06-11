package com.prm.domain.model;

import java.time.LocalDate;

/**
 * Domain model representing the assignment of an employee to a
 * project for a specific date range and utilisation percentage.
 *
 * Allocation rules:
 * - Total utilisation across overlapping allocations must not exceed 100%.
 * - fromDate must be before toDate.
 * - The project must be in ACTIVE or PLANNED status.
 */
public class Allocation {

    private Integer allocationId;
    /** user_id of the resource being allocated (references users.id / resource_profiles.user_id). */
    private Integer userId;
    private Integer projectId;
    private int utilisationPercentage;
    private LocalDate fromDate;
    private LocalDate toDate;
    private boolean active;
    private Integer createdBy;
    private java.time.LocalDateTime createdAt;

    public Allocation() {
    }

    public Allocation(Integer allocationId, Integer userId, Integer projectId,
                      int utilisationPercentage, LocalDate fromDate, LocalDate toDate, boolean active) {
        this.allocationId = allocationId;
        this.userId = userId;
        this.projectId = projectId;
        this.utilisationPercentage = utilisationPercentage;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.active = active;
    }

    public Integer getAllocationId() {
        return allocationId;
    }

    public void setAllocationId(Integer allocationId) {
        this.allocationId = allocationId;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    /** @deprecated use {@link #getUserId()} — retained for call-site compatibility during migration */
    @Deprecated
    public Integer getEmployeeId() {
        return userId;
    }

    /** @deprecated use {@link #setUserId(Integer)} */
    @Deprecated
    public void setEmployeeId(Integer id) {
        this.userId = id;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public int getUtilisationPercentage() {
        return utilisationPercentage;
    }

    public void setUtilisationPercentage(int utilisationPercentage) {
        this.utilisationPercentage = utilisationPercentage;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public void setFromDate(LocalDate fromDate) {
        this.fromDate = fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public Integer getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Integer createdBy) {
        this.createdBy = createdBy;
    }

    public java.time.LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(java.time.LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setToDate(LocalDate toDate) {
        this.toDate = toDate;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
