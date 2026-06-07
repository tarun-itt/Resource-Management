package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.ManagerProjectDetailResponse;
import com.prm.application.dto.ProjectResponse;
import com.prm.application.service.ManagerProjectService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Manager REST endpoints for project health monitoring (Screen 4.3).
 *
 * GET  /api/manager/projects          → List manager's own projects with health status
 * GET  /api/manager/projects/{id}     → Detailed view: milestones, allocations, risk flags
 */
@RestController
@RequestMapping("/api/manager/projects")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerProjectController {

	private final ManagerProjectService managerProjectService;

	public ManagerProjectController(ManagerProjectService managerProjectService) {
		this.managerProjectService = managerProjectService;
	}

	/**
	 * Screen 4.3 — List all projects owned by the authenticated manager.
	 */
	@GetMapping
	public ResponseEntity<ApiResponse<List<ProjectResponse>>> getMyProjects(
			Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		List<ProjectResponse> projects = managerProjectService.getMyProjects(managerUserId);
		return ResponseEntity.ok(ApiResponse.success(projects));
	}

	/**
	 * Screen 4.3 detail — Full project view including milestones (with overdue flag),
	 * current allocations, and server-computed risk flags.
	 */
	@GetMapping("/{projectId}")
	public ResponseEntity<ApiResponse<ManagerProjectDetailResponse>> getProjectDetail(
			@PathVariable Integer projectId, Authentication authentication) {
		Integer managerUserId = (Integer) authentication.getCredentials();
		ManagerProjectDetailResponse detail =
				managerProjectService.getProjectDetail(projectId, managerUserId);
		return ResponseEntity.ok(ApiResponse.success(detail));
	}
}
