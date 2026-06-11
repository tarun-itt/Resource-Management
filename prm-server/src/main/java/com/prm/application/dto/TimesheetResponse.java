package com.prm.application.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Enriched timesheet response for the employee view (Screens 5.2 and 5.1 confirmation).
 * Includes project names resolved from the allocation data.
 */
public class TimesheetResponse {

	private Integer timesheetId;
	private Integer employeeId;
	private String employeeName;
	private LocalDate weekStart;
	private int totalHours;
	private String status;
	private LocalDateTime submittedAt;
	private List<TimesheetEntryResponse> entries;

	// ── Getters and Setters ──────────────────────────────────────────────

	public Integer getTimesheetId() {
		return timesheetId;
	}

	public void setTimesheetId(Integer timesheetId) {
		this.timesheetId = timesheetId;
	}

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

	public LocalDate getWeekStart() {
		return weekStart;
	}

	public void setWeekStart(LocalDate weekStart) {
		this.weekStart = weekStart;
	}

	public int getTotalHours() {
		return totalHours;
	}

	public void setTotalHours(int totalHours) {
		this.totalHours = totalHours;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getSubmittedAt() {
		return submittedAt;
	}

	public void setSubmittedAt(LocalDateTime submittedAt) {
		this.submittedAt = submittedAt;
	}

	public List<TimesheetEntryResponse> getEntries() {
		return entries;
	}

	public void setEntries(List<TimesheetEntryResponse> entries) {
		this.entries = entries;
	}
}
