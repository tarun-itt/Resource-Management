package com.prm.application.dto;

import java.util.List;

/**
 * A single project line item within a timesheet response.
 * Enriches the raw entry data with the resolved project name.
 */
public class TimesheetEntryResponse {

	private Integer entryId;
	private Integer projectId;
	private String projectName;
	private int hoursLogged;
	private List<String> activityTags;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getEntryId() {
		return entryId;
	}

	public void setEntryId(Integer entryId) {
		this.entryId = entryId;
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

	public List<String> getActivityTags() {
		return activityTags;
	}

	public void setActivityTags(List<String> activityTags) {
		this.activityTags = activityTags;
	}
}
