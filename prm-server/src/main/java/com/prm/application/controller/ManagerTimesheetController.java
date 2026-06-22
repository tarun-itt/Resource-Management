package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.BlockedResourceEntry;
import com.prm.application.dto.TeamTimesheetEntry;
import com.prm.application.dto.TimesheetResponse;
import com.prm.application.service.ManagerTimesheetService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * Manager REST endpoints for team timesheet monitoring (Screen 4.4)
 * and Notification 1 freeze management.
 *
 * GET  /api/manager/timesheets                                       → Team list for current week
 * GET  /api/manager/timesheets?weekStart=YYYY-MM-DD                  → Team list for specific week
 * GET  /api/manager/timesheets/employees/{employeeId}               → [V] Single employee detail
 * GET  /api/manager/timesheets/employees/{employeeId}?weekStart=...  → [V] Detail for specific week
 * GET  /api/manager/timesheets/blocked                               → Frozen team members
 * POST /api/manager/timesheets/unblock/{employeeId}                  → Restore timesheet access
 */
@Tag(name = "Manager – Timesheets", description = "Monitor team timesheets, read-only (Manager only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/manager/timesheets")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerTimesheetController {

	private final ManagerTimesheetService managerTimesheetService;

	public ManagerTimesheetController(ManagerTimesheetService managerTimesheetService) {
		this.managerTimesheetService = managerTimesheetService;
	}

	@Operation(summary = "Get team timesheets",
			description = "Screen 4.4 — Team timesheets for the given week (defaults to current week). Returns one row per (employee, project). Missing submissions appear with status=MISSED.")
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

	@Operation(summary = "Get employee timesheet detail",
			description = "Screen 4.4 [V] — Per-project hours and activity tags for a single team member for the given week. Returns a MISSED summary when the employee did not submit.")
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

	@Operation(summary = "Get blocked team members",
			description = "Notification 1 — List all team members whose timesheet access is frozen after two missed reminders.")
	@GetMapping("/blocked")
	public ResponseEntity<ApiResponse<List<BlockedResourceEntry>>> getBlockedResources(
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		List<BlockedResourceEntry> blocked = managerTimesheetService.getBlockedResources(managerUserId);
		return ResponseEntity.ok(ApiResponse.success(blocked));
	}

	@Operation(summary = "Restore employee timesheet access",
			description = "Notification 1 — Unblock a frozen team member, allowing them to create and submit timesheets again. Sends an email to the employee notifying them of the restoration.")
	@PostMapping("/unblock/{employeeId}")
	public ResponseEntity<ApiResponse<Void>> unblockResource(
			@PathVariable Integer employeeId,
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		managerTimesheetService.unblockResource(managerUserId, employeeId);
		return ResponseEntity.ok(ApiResponse.success("Timesheet access restored successfully", null));
	}
}
