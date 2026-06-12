package com.prm.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * Request body for the AI Team Builder feature (Screen 4.5 option 3).
 * The manager defines every role they need to fill in a single request;
 * the AI searches the company-wide resource pool and assigns the best
 * available employee to each role in one pass.
 */
public class TeamBuildRequest {

    @NotEmpty(message = "At least one role must be specified")
    @Valid
    private List<TeamRoleRequest> roles;

    /** Optional — adds project name/status to the AI prompt for better context. */
    private Integer projectId;

    // ── Getters and Setters ──────────────────────────────────────────────

    public List<TeamRoleRequest> getRoles() {
        return roles;
    }

    public void setRoles(List<TeamRoleRequest> roles) {
        this.roles = roles;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }
}
