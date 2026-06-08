package com.prm.application.controller;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.PendingTimesheetReminder;
import com.prm.application.dto.SubmitTimesheetRequest;
import com.prm.application.dto.TimesheetResponse;
import com.prm.application.service.EmployeeService;
import com.prm.application.service.EmployeeTimesheetService;
import com.prm.domain.model.Employee;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Employee REST endpoints for timesheet submission and personal views (Screens 5.1 — 5.3).
 *
 * POST /api/employee/timesheets                  → Submit weekly timesheet
 * GET  /api/employee/timesheets                  → View all my timesheets
 * GET  /api/employee/timesheets/reminder         → Pending submission reminder
 * GET  /api/employee/timesheets/{id}             → View single timesheet detail
 * GET  /api/employee/allocations                 → View my current allocations
 */
@RestController
@RequestMapping("/api/employee")
@PreAuthorize("hasRole('EMPLOYEE')")
public class EmployeeController {

	private final EmployeeTimesheetService timesheetService;
	private final EmployeeService employeeService;

	public EmployeeController(EmployeeTimesheetService timesheetService,
			EmployeeService employeeService) {
		this.timesheetService = timesheetService;
		this.employeeService = employeeService;
	}

	/**
	 * Screen 5.1 — Submit a weekly timesheet.
	 * Resolves the employee profile from the JWT's userId automatically.
	 */
	@PostMapping("/timesheets")
	public ResponseEntity<ApiResponse<TimesheetResponse>> submitTimesheet(
			@Valid @RequestBody SubmitTimesheetRequest request, Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		TimesheetResponse created = timesheetService.submitTimesheet(employeeId, request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Timesheet submitted successfully", created));
	}

	/**
	 * Screen 5.2 — List all timesheets for the authenticated employee.
	 */
	@GetMapping("/timesheets")
	public ResponseEntity<ApiResponse<List<TimesheetResponse>>> getMyTimesheets(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getMyTimesheets(employeeId)));
	}

	/**
	 * Screen 5 reminder banner — Check for a missing timesheet from last week.
	 */
	@GetMapping("/timesheets/reminder")
	public ResponseEntity<ApiResponse<PendingTimesheetReminder>> getPendingReminder(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getPendingReminder(employeeId)));
	}

	/**
	 * Screen 5.2 [V] — Detailed view of a single timesheet with activity tags.
	 */
	@GetMapping("/timesheets/{timesheetId}")
	public ResponseEntity<ApiResponse<TimesheetResponse>> getTimesheetDetail(
			@PathVariable Integer timesheetId, Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(
				ApiResponse.success(timesheetService.getTimesheetDetail(employeeId, timesheetId)));
	}

	/**
	 * Screen 5.3 — View all active allocations for the authenticated employee.
	 */
	@GetMapping("/allocations")
	public ResponseEntity<ApiResponse<List<AllocationResponse>>> getMyAllocations(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getMyAllocations(employeeId)));
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	/**
	 * Resolves the employee's internal profile ID from the JWT userId.
	 * The JWT credential carries the userId; we look up the linked employee profile.
	 */
	private Integer resolveEmployeeId(Authentication authentication) {
		Integer userId = (Integer) authentication.getCredentials();
		Employee employee = employeeService.getEmployeeByUserId(userId);
		return employee.getEmployeeId();
	}
}
