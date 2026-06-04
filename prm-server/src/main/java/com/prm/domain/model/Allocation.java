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
    private Integer employeeId;
    private Integer projectId;
    private int utilisationPercentage;
    private LocalDate fromDate;
    private LocalDate toDate;
    private boolean active;

    public Allocation() {
    }

    public Allocation(Integer allocationId, Integer employeeId, Integer projectId,
                      int utilisationPercentage, LocalDate fromDate, LocalDate toDate, boolean active) {
        this.allocationId = allocationId;
        this.employeeId = employeeId;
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

    public Integer getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Integer employeeId) {
        this.employeeId = employeeId;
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
