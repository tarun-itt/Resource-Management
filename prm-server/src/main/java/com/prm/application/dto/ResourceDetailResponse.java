package com.prm.application.dto;

import java.util.List;

/**
 * Detailed employee view for the manager dashboard drill-down (Screen 4.1 — [D] option).
 * Includes active allocations and recent activity tags aggregated from the last 4 weeks
 * of submitted timesheets.
 */
public class ResourceDetailResponse {

	private Integer employeeId;
	private String name;
	private String department;
	private String designation;
	private String status;
	private int currentUtilisation;
	private List<String> profileSkills;
	private List<AllocationResponse> activeAllocations;
	private List<String> recentActivityTags;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getEmployeeId() {
		return employeeId;
	}

	public void setEmployeeId(Integer employeeId) {
		this.employeeId = employeeId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String department) {
		this.department = department;
	}

	public String getDesignation() {
		return designation;
	}

	public void setDesignation(String designation) {
		this.designation = designation;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public int getCurrentUtilisation() {
		return currentUtilisation;
	}

	public void setCurrentUtilisation(int currentUtilisation) {
		this.currentUtilisation = currentUtilisation;
	}

	public List<String> getProfileSkills() {
		return profileSkills;
	}

	public void setProfileSkills(List<String> profileSkills) {
		this.profileSkills = profileSkills;
	}

	public List<AllocationResponse> getActiveAllocations() {
		return activeAllocations;
	}

	public void setActiveAllocations(List<AllocationResponse> activeAllocations) {
		this.activeAllocations = activeAllocations;
	}

	public List<String> getRecentActivityTags() {
		return recentActivityTags;
	}

	public void setRecentActivityTags(List<String> recentActivityTags) {
		this.recentActivityTags = recentActivityTags;
	}
}
