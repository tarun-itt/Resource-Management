package com.prm.application.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * A single project entry within a timesheet submission.
 * One entry per project the employee was allocated to during the week.
 */
public class TimesheetEntryRequest {

	@NotNull(message = "Project ID is required")
	private Integer projectId;

	@NotNull(message = "Hours logged is required")
	@Min(value = 0, message = "Hours logged cannot be negative")
	private Integer hoursLogged;

	@NotNull(message = "Activity tags are required")
	private List<String> activityTags;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getProjectId() {
		return projectId;
	}

	public void setProjectId(Integer projectId) {
		this.projectId = projectId;
	}

	public Integer getHoursLogged() {
		return hoursLogged;
	}

	public void setHoursLogged(Integer hoursLogged) {
		this.hoursLogged = hoursLogged;
	}

	public List<String> getActivityTags() {
		return activityTags;
	}

	public void setActivityTags(List<String> activityTags) {
		this.activityTags = activityTags;
	}
}
