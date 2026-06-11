package com.prm.application.dto;

import java.time.LocalDate;

/**
 * Request DTO for updating an existing milestone (Screen 3.2.4).
 * All fields are optional — only non-null values are applied.
 */
public class UpdateMilestoneRequest {

    private String title;
    private LocalDate dueDate;
    private Integer storyPoints;

    /** NOT_STARTED | IN_PROGRESS | DONE */
    private String status;

    // ── Getters and Setters ────────────────────────────────────────

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Integer getStoryPoints() {
        return storyPoints;
    }

    public void setStoryPoints(Integer storyPoints) {
        this.storyPoints = storyPoints;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
