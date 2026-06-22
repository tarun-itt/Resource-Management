package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * A single role slot in a team-build request.
 * The manager names the role, lists the skills it requires, and
 * optionally specifies a proficiency level (e.g. "Senior", "Mid", "Junior").
 */
public class TeamRoleRequest {

    @NotBlank(message = "Role name is required")
    private String roleName;

    @NotEmpty(message = "At least one required skill must be specified")
    private List<String> requiredSkills;

    /** Optional — e.g. "Senior", "Mid-level", "Junior". Included in the AI prompt for context. */
    private String proficiency;

    // ── Getters and Setters ──────────────────────────────────────────────

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public List<String> getRequiredSkills() {
        return requiredSkills;
    }

    public void setRequiredSkills(List<String> requiredSkills) {
        this.requiredSkills = requiredSkills;
    }

    public String getProficiency() {
        return proficiency;
    }

    public void setProficiency(String proficiency) {
        this.proficiency = proficiency;
    }
}
