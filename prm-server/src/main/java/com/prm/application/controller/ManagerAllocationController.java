package com.prm.application.controller;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.CreateAllocationRequest;
import com.prm.application.service.ManagerAllocationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Manager REST endpoints for resource allocation (Screen 4.2).
 *
 * POST /api/manager/allocations                              → Direct allocation
 * PUT  /api/manager/allocations/{id}/end                    → End allocation
 * GET  /api/manager/allocations/project/{projectId}         → List allocations for owned project
 */
@RestController
@RequestMapping("/api/manager/allocations")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerAllocationController {

	private final ManagerAllocationService managerAllocationService;

	public ManagerAllocationController(ManagerAllocationService managerAllocationService) {
		this.managerAllocationService = managerAllocationService;
	}

	/**
	 * Screen 4.2 option 2 — Directly allocate an employee to one of the manager's projects.
	 * Enforces: project ownership, employee team membership, and the 100% utilisation cap.
	 */
	@PostMapping
	public ResponseEntity<ApiResponse<AllocationResponse>> createAllocation(
			@Valid @RequestBody CreateAllocationRequest request, Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		AllocationResponse created = managerAllocationService.createAllocation(request, managerUserId);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.success("Allocation created successfully", created));
	}

	/**
	 * Screen 4.2 option 3 — End an active allocation on one of the manager's projects.
	 */
	@PutMapping("/{allocationId}/end")
	public ResponseEntity<ApiResponse<Void>> endAllocation(
			@PathVariable Integer allocationId, Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		managerAllocationService.endAllocation(allocationId, managerUserId);
		return ResponseEntity.ok(ApiResponse.success("Allocation ended successfully"));
	}

	/**
	 * List all active allocations on a specific project owned by this manager.
	 */
	@GetMapping("/project/{projectId}")
	public ResponseEntity<ApiResponse<List<AllocationResponse>>> getProjectAllocations(
			@PathVariable Integer projectId, Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		List<AllocationResponse> allocations =
				managerAllocationService.getAllocationsByProject(projectId, managerUserId);
		return ResponseEntity.ok(ApiResponse.success(allocations));
	}
}
