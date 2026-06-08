package com.prm.application.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

/**
 * Request body for timesheet submission (Screen 5.1).
 * The employee provides the week start date and hours per project.
 */
public class SubmitTimesheetRequest {

	@NotNull(message = "Week start date is required")
	private LocalDate weekStart;

	@NotNull(message = "Timesheet entries are required")
	@NotEmpty(message = "At least one project entry is required")
	@Valid
	private List<TimesheetEntryRequest> entries;

	// ── Getters and Setters ──────────────────────────────────────────────

	public LocalDate getWeekStart() {
		return weekStart;
	}

	public void setWeekStart(LocalDate weekStart) {
		this.weekStart = weekStart;
	}

	public List<TimesheetEntryRequest> getEntries() {
		return entries;
	}

	public void setEntries(List<TimesheetEntryRequest> entries) {
		this.entries = entries;
	}
}
