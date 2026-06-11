package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for AI skill-match queries (Screen 4.5 / 4.2 AI-assisted path).
 *
 * <p>{@code projectId} is optional. When provided, the project name is included
 * in the AI prompt so the model understands what the role is being staffed for.
 * Corresponds to BRD Screen 4.2 "Step 1 — Select Project".
 */
public class AiSkillMatchRequest {

    @NotBlank(message = "Query is required")
    private String query;

    /** Optional — the project being staffed. Adds project context to the AI prompt. */
    private Integer projectId;

    // ── Getters and Setters ──────────────────────────────────────────────

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }
}
