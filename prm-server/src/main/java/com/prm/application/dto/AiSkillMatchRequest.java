package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for AI skill-match queries (Screen 4.5 / 4.2 AI-assisted path).
 */
public class AiSkillMatchRequest {

    @NotBlank(message = "Query is required")
    private String query;

    // ── Getters and Setters ──────────────────────────────────────────────

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }
}
