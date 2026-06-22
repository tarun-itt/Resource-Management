package com.prm.application.dto;

import java.time.LocalDateTime;

/**
 * DTO returned in the Manager's "blocked resources" list.
 * Represents a team member whose timesheet access has been frozen
 * after two missed reminders.
 */
public class BlockedResourceEntry {

    private Integer employeeId;
    private String employeeName;
    private String email;
    private String designation;
    private LocalDateTime frozenAt;

    public BlockedResourceEntry() {
    }

    public BlockedResourceEntry(Integer employeeId, String employeeName, String email,
                                 String designation, LocalDateTime frozenAt) {
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.email = email;
        this.designation = designation;
        this.frozenAt = frozenAt;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public LocalDateTime getFrozenAt() {
        return frozenAt;
    }

    public void setFrozenAt(LocalDateTime frozenAt) {
        this.frozenAt = frozenAt;
    }
}
