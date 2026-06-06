package com.prm.application.dto;

import java.time.LocalDate;

/**
 * Response DTO for allocation data — enriched with employee and project names
 * for display in Screen 3.3 (View All Allocations).
 */
public class AllocationResponse {

    private Integer allocationId;
    private Integer employeeId;
    private String employeeName;
    private Integer projectId;
    private String projectName;
    private int utilisationPercentage;
    private LocalDate fromDate;
    private LocalDate toDate;
    private boolean active;

    // ── Getters and Setters ────────────────────────────────────────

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

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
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
