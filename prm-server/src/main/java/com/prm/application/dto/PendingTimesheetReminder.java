package com.prm.application.dto;

import java.time.LocalDate;

/**
 * Response indicating whether the employee has a pending (unsubmitted) timesheet
 * for the most recently completed week. Drives the reminder banner on Screen 5.
 */
public class PendingTimesheetReminder {

	private boolean hasPending;
	private LocalDate pendingWeekStart;

	// ── Getters and Setters ──────────────────────────────────────────────

	public boolean isHasPending() {
		return hasPending;
	}

	public void setHasPending(boolean hasPending) {
		this.hasPending = hasPending;
	}

	public LocalDate getPendingWeekStart() {
		return pendingWeekStart;
	}

	public void setPendingWeekStart(LocalDate pendingWeekStart) {
		this.pendingWeekStart = pendingWeekStart;
	}
}
