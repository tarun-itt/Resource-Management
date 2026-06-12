package com.prm.application.controller;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.PendingTimesheetReminder;
import com.prm.application.dto.SubmitTimesheetRequest;
import com.prm.application.dto.TimesheetResponse;
import com.prm.application.service.ResourceService;
import com.prm.application.service.ResourceTimesheetService;
import com.prm.domain.model.Resource;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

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
@Tag(name = "Employee", description = "Timesheet submission and allocation views (Employee only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/employee")
@PreAuthorize("hasRole('EMPLOYEE')")
public class ResourceController {

	private final ResourceTimesheetService timesheetService;
	private final ResourceService employeeService;

	public ResourceController(ResourceTimesheetService timesheetService,
			ResourceService employeeService) {
		this.timesheetService = timesheetService;
		this.employeeService = employeeService;
	}

	@Operation(summary = "Submit weekly timesheet", description = "Screen 5.1 — Submit a weekly timesheet for the authenticated employee.")
	@PostMapping("/timesheets")
	public ResponseEntity<ApiResponse<TimesheetResponse>> submitTimesheet(
			@Valid @RequestBody SubmitTimesheetRequest request, Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		TimesheetResponse created = timesheetService.submitTimesheet(employeeId, request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Timesheet submitted successfully", created));
	}

	@Operation(summary = "List my timesheets", description = "Screen 5.2 — Retrieve all timesheets for the authenticated employee.")
	@GetMapping("/timesheets")
	public ResponseEntity<ApiResponse<List<TimesheetResponse>>> getMyTimesheets(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getMyTimesheets(employeeId)));
	}

	@Operation(summary = "Get pending timesheet reminder", description = "Check for a missing timesheet from last week. Returns a reminder banner payload.")
	@GetMapping("/timesheets/reminder")
	public ResponseEntity<ApiResponse<PendingTimesheetReminder>> getPendingReminder(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getPendingReminder(employeeId)));
	}

	@Operation(summary = "Get timesheet detail", description = "Screen 5.2 [V] — Detailed view of a single timesheet with activity tags.")
	@GetMapping("/timesheets/{timesheetId}")
	public ResponseEntity<ApiResponse<TimesheetResponse>> getTimesheetDetail(
			@PathVariable Integer timesheetId, Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(
				ApiResponse.success(timesheetService.getTimesheetDetail(employeeId, timesheetId)));
	}

	@Operation(summary = "List my allocations", description = "Screen 5.3 — Retrieve all active allocations for the authenticated employee.")
	@GetMapping("/allocations")
	public ResponseEntity<ApiResponse<List<AllocationResponse>>> getMyAllocations(
			Authentication authentication) {
		Integer employeeId = resolveEmployeeId(authentication);
		return ResponseEntity.ok(ApiResponse.success(timesheetService.getMyAllocations(employeeId)));
	}

	// ── Private Helpers ──────────────────────────────────────────────────

	/**
	 * Resolves the employee's profile ID from the JWT userId.
	 * userId IS the primary key of resource_profiles, so no lookup is needed.
	 */
	private Integer resolveEmployeeId(Authentication authentication) {
		return (Integer) authentication.getCredentials();
	}
}
