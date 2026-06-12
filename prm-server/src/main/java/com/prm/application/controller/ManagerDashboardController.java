package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.ResourceDetailResponse;
import com.prm.application.dto.ResourceDashboardResponse;
import com.prm.application.service.ManagerDashboardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manager REST endpoints for the Resource Dashboard (Screen 4.1).
 *
 * GET  /api/manager/dashboard                          → Team dashboard (bench + active split)
 * GET  /api/manager/dashboard/employees/{employeeId}   → Employee drill-down detail
 */
@Tag(name = "Manager – Dashboard", description = "Team resource dashboard (Manager only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/manager/dashboard")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerDashboardController {

	private final ManagerDashboardService dashboardService;

	public ManagerDashboardController(ManagerDashboardService dashboardService) {
		this.dashboardService = dashboardService;
	}

	@Operation(summary = "Get team dashboard", description = "Screen 4.1 — Team resource dashboard split by bench / active, scoped to the manager's own team.")
	@GetMapping
	public ResponseEntity<ApiResponse<ResourceDashboardResponse>> getDashboard(
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		ResourceDashboardResponse dashboard = dashboardService.buildDashboard(managerUserId);
		return ResponseEntity.ok(ApiResponse.success(dashboard));
	}

	@Operation(summary = "Get employee detail", description = "Screen 4.1 [D] — Detailed view of a single employee in the manager's team.")
	@GetMapping("/employees/{employeeId}")
	public ResponseEntity<ApiResponse<ResourceDetailResponse>> getEmployeeDetail(
			@PathVariable Integer employeeId, Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		ResourceDetailResponse detail = dashboardService.getEmployeeDetail(employeeId, managerUserId);
		return ResponseEntity.ok(ApiResponse.success(detail));
	}
}
