package com.prm.application.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for assigning or changing a manager for an employee.
 * Maps to Screen 3.1.4 — Assign Manager (Admin action).
 */
public class AssignManagerRequest {

    @NotNull(message = "Manager user ID is required")
    private Integer managerUserId;

    public AssignManagerRequest() {
    }

    public Integer getManagerUserId() {
        return managerUserId;
    }

    public void setManagerUserId(Integer managerUserId) {
        this.managerUserId = managerUserId;
    }
}
