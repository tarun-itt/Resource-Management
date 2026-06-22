package com.prm.domain.model;

import com.prm.domain.model.enums.ResourceStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing an employee's work profile.
 * Linked to a User account via userId. Created separately by Admin
 * after the user account exists.
 */
public class Resource {

    /**
     * The user ID — this is also the primary key of resource_profiles.
     * There is no separate "employee id" anymore; the user's own ID identifies them.
     */
    private Integer userId;
    private Integer managerId;
    private String fullName;
    private String email;
    private String department;
    private String designation;
    private ResourceStatus status;
    private boolean active;
    private boolean timesheetFrozen;
    private LocalDateTime frozenAt;
    private List<UserSkill> skills = new ArrayList<>();

    public Resource() {
    }

    public Resource(Integer userId, Integer managerId, String fullName, String email,
                    String department, String designation, ResourceStatus status, boolean active) {
        this.userId = userId;
        this.managerId = managerId;
        this.fullName = fullName;
        this.email = email;
        this.department = department;
        this.designation = designation;
        this.status = status;
        this.active = active;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getManagerId() {
        return managerId;
    }

    public void setManagerId(Integer managerId) {
        this.managerId = managerId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public ResourceStatus getStatus() {
        return status;
    }

    public void setStatus(ResourceStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isTimesheetFrozen() {
        return timesheetFrozen;
    }

    public void setTimesheetFrozen(boolean timesheetFrozen) {
        this.timesheetFrozen = timesheetFrozen;
    }

    public LocalDateTime getFrozenAt() {
        return frozenAt;
    }

    public void setFrozenAt(LocalDateTime frozenAt) {
        this.frozenAt = frozenAt;
    }

    public List<UserSkill> getSkills() {
        return skills;
    }

    public void setSkills(List<UserSkill> skills) {
        this.skills = skills;
    }
}
