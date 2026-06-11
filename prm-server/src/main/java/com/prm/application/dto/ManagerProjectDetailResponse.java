package com.prm.application.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Detailed project response for the Manager view (Screen 4.3 project drill-down).
 * Includes milestones with overdue flags, currently allocated resources,
 * and server-computed risk flags based on milestone and timesheet data.
 */
public class ManagerProjectDetailResponse {

	private Integer projectId;
	private String name;
	private String description;
	private LocalDate startDate;
	private LocalDate endDate;
	private String status;
	private String health;
	private int totalStoryPoints;
	private int spDone;
	private List<ManagerMilestoneEntry> milestones;
	private List<AllocationResponse> allocations;
	private List<String> riskFlags;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getProjectId() {
		return projectId;
	}

	public void setProjectId(Integer projectId) {
		this.projectId = projectId;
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

	public List<ManagerMilestoneEntry> getMilestones() {
		return milestones;
	}

	public void setMilestones(List<ManagerMilestoneEntry> milestones) {
		this.milestones = milestones;
	}

	public List<AllocationResponse> getAllocations() {
		return allocations;
	}

	public void setAllocations(List<AllocationResponse> allocations) {
		this.allocations = allocations;
	}

	public List<String> getRiskFlags() {
		return riskFlags;
	}

	public void setRiskFlags(List<String> riskFlags) {
		this.riskFlags = riskFlags;
	}
}
