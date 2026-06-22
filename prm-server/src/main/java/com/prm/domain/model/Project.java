package com.prm.domain.model;

import com.prm.domain.model.enums.ProjectHealth;
import com.prm.domain.model.enums.ProjectStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing a project managed by a delivery manager.
 * Projects contain milestones and have employees allocated to them.
 */
public class Project {

    private Integer projectId;
    private Integer managerId;
    private String name;
    private String description;
    private LocalDate startDate;
    private LocalDate endDate;
    private ProjectStatus status;
    private ProjectHealth health;
    private int totalStoryPoints;
    private LocalDateTime atRiskNotifiedAt;
    private List<Milestone> milestones = new ArrayList<>();

    public Project() {
    }

    public Project(Integer projectId, Integer managerId, String name, String description,
                   LocalDate startDate, LocalDate endDate, ProjectStatus status, ProjectHealth health,
                   int totalStoryPoints) {
        this.projectId = projectId;
        this.managerId = managerId;
        this.name = name;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.health = health;
        this.totalStoryPoints = totalStoryPoints;
    }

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

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
    }

    public ProjectHealth getHealth() {
        return health;
    }

    public void setHealth(ProjectHealth health) {
        this.health = health;
    }

    public int getTotalStoryPoints() {
        return totalStoryPoints;
    }

    public void setTotalStoryPoints(int totalStoryPoints) {
        this.totalStoryPoints = totalStoryPoints;
    }

    public List<Milestone> getMilestones() {
        return milestones;
    }

    public void setMilestones(List<Milestone> milestones) {
        this.milestones = milestones;
    }

    public LocalDateTime getAtRiskNotifiedAt() {
        return atRiskNotifiedAt;
    }

    public void setAtRiskNotifiedAt(LocalDateTime atRiskNotifiedAt) {
        this.atRiskNotifiedAt = atRiskNotifiedAt;
    }
}
