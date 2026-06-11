package com.prm.domain.model;

import com.prm.domain.model.enums.MilestoneStatus;

import java.time.LocalDate;

/**
 * Domain model representing a milestone within a project.
 * Milestones track key deliverables and their progress.
 */
public class Milestone {

    private Integer milestoneId;
    private Integer projectId;
    private String title;
    private LocalDate dueDate;
    private int storyPoints;
    private MilestoneStatus status;
    private boolean active = true;

    public Milestone() {
    }

    public Milestone(Integer milestoneId, Integer projectId, String title,
                     LocalDate dueDate, int storyPoints, MilestoneStatus status) {
        this.milestoneId = milestoneId;
        this.projectId = projectId;
        this.title = title;
        this.dueDate = dueDate;
        this.storyPoints = storyPoints;
        this.status = status;
    }

    public Integer getMilestoneId() {
        return milestoneId;
    }

    public void setMilestoneId(Integer milestoneId) {
        this.milestoneId = milestoneId;
    }

    public Integer getProjectId() {
        return projectId;
    }

    public void setProjectId(Integer projectId) {
        this.projectId = projectId;
    }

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

    public MilestoneStatus getStatus() {
        return status;
    }

    public void setStatus(MilestoneStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
