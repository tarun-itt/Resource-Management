package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/**
 * Request DTO for adding a milestone to a project (Screen 3.2.4).
 */
public class CreateMilestoneRequest {

    @NotBlank(message = "Milestone title is required")
    private String title;

    @NotNull(message = "Due date is required")
    private LocalDate dueDate;

    private int storyPoints;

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

    public int getStoryPoints() {
        return storyPoints;
    }

    public void setStoryPoints(int storyPoints) {
        this.storyPoints = storyPoints;
    }
}
