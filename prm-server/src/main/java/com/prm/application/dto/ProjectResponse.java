package com.prm.application.dto;

import com.prm.domain.model.Milestone;

import java.time.LocalDate;
import java.util.List;

/**
 * Response DTO for project data.
 * Includes computed story-points fields (SP Done / Total) as seen in
 * Screen 3.2.2 (list) and Screen 3.2.4 (milestones view).
 */
public class ProjectResponse {

    private Integer projectId;
    private Integer managerId;
    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private String health;
    private int totalStoryPoints;

    /** Sum of storyPoints for all DONE milestones on this project. */
    private int spDone;

    /** Populated when fetching a single project or milestones view. */
    private List<Milestone> milestones;

    // ── Getters and Setters ────────────────────────────────────────

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

    public Integer getManagerId() {
        return managerId;
    }

    public void setManagerId(Integer managerId) {
        this.managerId = managerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getHealth() {
        return health;
    }

    public void setHealth(String health) {
        this.health = health;
    }

    public int getTotalStoryPoints() {
        return totalStoryPoints;
    }

    public void setTotalStoryPoints(int totalStoryPoints) {
        this.totalStoryPoints = totalStoryPoints;
    }

    public int getSpDone() {
        return spDone;
    }

    public void setSpDone(int spDone) {
        this.spDone = spDone;
    }

    public List<Milestone> getMilestones() {
        return milestones;
    }

    public void setMilestones(List<Milestone> milestones) {
        this.milestones = milestones;
    }
}
