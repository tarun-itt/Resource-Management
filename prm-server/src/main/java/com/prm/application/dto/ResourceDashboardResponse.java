package com.prm.application.dto;

import java.util.List;

/**
 * Response DTO for the Resource Dashboard (Screen 4.1).
 * Partitions the manager's direct team into bench and active employees.
 */
public class ResourceDashboardResponse {

	private List<ResourceDashboardEntry> benchEmployees;
	private List<ResourceDashboardEntry> activeEmployees;

	// ── Getters and Setters ──────────────────────────────────────────────

	public List<ResourceDashboardEntry> getBenchEmployees() {
		return benchEmployees;
	}

	public void setBenchEmployees(List<ResourceDashboardEntry> benchEmployees) {
		this.benchEmployees = benchEmployees;
	}

	public List<ResourceDashboardEntry> getActiveEmployees() {
		return activeEmployees;
	}

	public void setActiveEmployees(List<ResourceDashboardEntry> activeEmployees) {
		this.activeEmployees = activeEmployees;
	}
}
