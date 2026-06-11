package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.TeamTimesheetEntry;
import com.prm.application.dto.TimesheetResponse;
import com.prm.application.service.ManagerTimesheetService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Manager REST endpoints for team timesheet monitoring (Screen 4.4).
 * Read-only — managers cannot approve, reject, or modify timesheets.
 *
 * GET  /api/manager/timesheets                                       → Team list for current week
 * GET  /api/manager/timesheets?weekStart=YYYY-MM-DD                  → Team list for specific week
 * GET  /api/manager/timesheets/employees/{employeeId}               → [V] Single employee detail
 * GET  /api/manager/timesheets/employees/{employeeId}?weekStart=...  → [V] Detail for specific week
 */
@RestController
@RequestMapping("/api/manager/timesheets")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerTimesheetController {

	private final ManagerTimesheetService managerTimesheetService;

	public ManagerTimesheetController(ManagerTimesheetService managerTimesheetService) {
		this.managerTimesheetService = managerTimesheetService;
	}

	/**
	 * Screen 4.4 — Team timesheets for the given week.
	 * Defaults to the current week's Monday when {@code weekStart} is omitted.
	 * Returns one row per (employee, project). Employees who missed the timesheet
	 * appear with {@code status = "MISSED"} and zero hours.
	 */
	@GetMapping
	public ResponseEntity<ApiResponse<List<TeamTimesheetEntry>>> getTeamTimesheets(
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		List<TeamTimesheetEntry> entries =
				managerTimesheetService.getTeamTimesheets(managerUserId, weekStart);
		return ResponseEntity.ok(ApiResponse.success(entries));
	}

	/**
	 * Screen 4.4 [V] — Detailed timesheet for a single team member.
	 * Returns per-project hours and activity tags for the given week.
	 * Defaults to the current week's Monday when {@code weekStart} is omitted.
	 * Returns a MISSED summary when the employee did not submit.
	 */
	@GetMapping("/employees/{employeeId}")
	public ResponseEntity<ApiResponse<TimesheetResponse>> getEmployeeTimesheetDetail(
			@PathVariable Integer employeeId,
			@RequestParam(required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		TimesheetResponse detail =
				managerTimesheetService.getEmployeeTimesheetDetail(managerUserId, employeeId, weekStart);
		return ResponseEntity.ok(ApiResponse.success(detail));
	}
}
