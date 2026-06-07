package com.prm.application.dto;

import java.util.List;

/**
 * Response DTO for the Resource Dashboard (Screen 4.1).
 * Partitions the manager's direct team into bench and active employees.
 */
public class ResourceDashboardResponse {

	private List<EmployeeDashboardEntry> benchEmployees;
	private List<EmployeeDashboardEntry> activeEmployees;

	// ── Getters and Setters ──────────────────────────────────────────────

	public List<EmployeeDashboardEntry> getBenchEmployees() {
		return benchEmployees;
	}

	public void setBenchEmployees(List<EmployeeDashboardEntry> benchEmployees) {
		this.benchEmployees = benchEmployees;
	}

	public List<EmployeeDashboardEntry> getActiveEmployees() {
		return activeEmployees;
	}

	public void setActiveEmployees(List<EmployeeDashboardEntry> activeEmployees) {
		this.activeEmployees = activeEmployees;
	}
}
