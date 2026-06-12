package com.prm.application.dto;

import java.util.List;

/**
 * Represents a single employee row in the Resource Dashboard (Screen 4.1).
 * For BENCH employees, the skills list is populated.
 * For ALLOCATED employees, currentUtilisation reflects their today-active allocation total.
 */
public class ResourceDashboardEntry {

	private Integer employeeId;
	private String name;
	private String department;
	private String status;
	private int currentUtilisation;
	private List<String> skills;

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

	public List<String> getSkills() {
		return skills;
	}

	public void setSkills(List<String> skills) {
		this.skills = skills;
	}
}
