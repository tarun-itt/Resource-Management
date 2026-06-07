package com.prm.application.dto;

import java.time.LocalDate;

/**
 * Milestone entry for the Manager project detail view (Screen 4.3).
 * Extends the base milestone data with a server-computed {@code overdue} flag.
 */
public class ManagerMilestoneEntry {

	private Integer milestoneId;
	private String title;
	private LocalDate dueDate;
	private int storyPoints;
	private String status;
	private boolean overdue;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getMilestoneId() {
		return milestoneId;
	}

	public void setMilestoneId(Integer milestoneId) {
		this.milestoneId = milestoneId;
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

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public boolean isOverdue() {
		return overdue;
	}

	public void setOverdue(boolean overdue) {
		this.overdue = overdue;
	}
}
