package com.prm.application.dto;

import java.time.LocalDate;

/**
 * Response indicating whether the employee has a pending (unsubmitted) timesheet
 * for the most recently completed week. Drives the reminder banner on Screen 5.
 * Also carries the {@code timesheetFrozen} flag so the client can block
 * create/submit immediately without a separate API call.
 */
public class PendingTimesheetReminder {

	private boolean hasPending;
	private LocalDate pendingWeekStart;
	/** True when the employee's timesheet access has been frozen after two missed reminders. */
	private boolean timesheetFrozen;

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

	public boolean isTimesheetFrozen() {
		return timesheetFrozen;
	}

	public void setTimesheetFrozen(boolean timesheetFrozen) {
		this.timesheetFrozen = timesheetFrozen;
	}
}
