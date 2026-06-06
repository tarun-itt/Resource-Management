package com.prm.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Request DTO for creating a new resource allocation.
 * Used by Admin (Screen 3.3) and Manager (Day 4) flows.
 */
public class CreateAllocationRequest {

    @NotNull(message = "Employee ID is required")
    private Integer employeeId;

    @NotNull(message = "Project ID is required")
    private Integer projectId;

    @NotNull(message = "Utilisation percentage is required")
    @Min(value = 1, message = "Utilisation must be at least 1%")
    @Max(value = 100, message = "Utilisation cannot exceed 100%")
    private Integer utilisationPercentage;

    @NotNull(message = "From date is required")
    private LocalDate fromDate;

    @NotNull(message = "To date is required")
    private LocalDate toDate;

    // ── Getters and Setters ────────────────────────────────────────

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

    public Integer getUtilisationPercentage() {
        return utilisationPercentage;
    }

    public void setUtilisationPercentage(Integer utilisationPercentage) {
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
}
