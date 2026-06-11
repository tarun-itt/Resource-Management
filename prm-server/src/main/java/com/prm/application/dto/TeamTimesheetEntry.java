package com.prm.application.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * A single row in the Manager's team timesheets view (Screen 4.4).
 * One entry represents one employee's hours on one project for the given week.
 * Missing timesheets appear with {@code hoursLogged = 0} and {@code status = "MISSED"}.
 */
public class TeamTimesheetEntry {

	private Integer employeeId;
	private String employeeName;
	private Integer projectId;
	private String projectName;
	private int hoursLogged;
	private LocalDate weekStart;
	private String status;
	private List<String> activityTags;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getEmployeeId() {
		return employeeId;
	}

	public void setEmployeeId(Integer employeeId) {
		this.employeeId = employeeId;
	}

	public String getEmployeeName() {
		return employeeName;
	}

	public void setEmployeeName(String employeeName) {
		this.employeeName = employeeName;
	}

	public Integer getProjectId() {
		return projectId;
	}

	public void setProjectId(Integer projectId) {
		this.projectId = projectId;
	}

	public String getProjectName() {
		return projectName;
	}

	public void setProjectName(String projectName) {
		this.projectName = projectName;
	}

	public int getHoursLogged() {
		return hoursLogged;
	}

	public void setHoursLogged(int hoursLogged) {
		this.hoursLogged = hoursLogged;
	}

	public LocalDate getWeekStart() {
		return weekStart;
	}

	public void setWeekStart(LocalDate weekStart) {
		this.weekStart = weekStart;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public List<String> getActivityTags() {
		return activityTags;
	}

	public void setActivityTags(List<String> activityTags) {
		this.activityTags = activityTags;
	}
}
