package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.CreateMilestoneRequest;
import com.prm.application.dto.CreateProjectRequest;
import com.prm.application.dto.ProjectResponse;
import com.prm.application.dto.UpdateMilestoneRequest;
import com.prm.application.dto.UpdateProjectRequest;
import com.prm.application.service.ProjectService;
import com.prm.domain.model.Milestone;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin REST endpoints for managing projects and milestones.
 *
 * POST   /api/admin/projects                                       → Create project
 * GET    /api/admin/projects                                       → List all projects
 * GET    /api/admin/projects/{id}                                  → Get project (with milestones)
 * PUT    /api/admin/projects/{id}                                  → Update project
 *
 * GET    /api/admin/projects/{projectId}/milestones                → List milestones
 * POST   /api/admin/projects/{projectId}/milestones                → Add milestone
 * PUT    /api/admin/projects/{projectId}/milestones/{milestoneId}  → Update milestone
 * DELETE /api/admin/projects/{projectId}/milestones/{milestoneId}  → Delete milestone
 */
@Tag(name = "Admin – Projects", description = "Manage projects and milestones (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/projects")
@PreAuthorize("hasRole('ADMIN')")
public class AdminProjectController {

    private final ProjectService projectService;

    public AdminProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // ── Project Endpoints ────────────────────────────────────────────

    @Operation(summary = "Create project", description = "Screen 3.2.1 — Create a new project.")
    @PostMapping
    public ResponseEntity<ApiResponse<ProjectResponse>> createProject(
            @Valid @RequestBody CreateProjectRequest request) {

        ProjectResponse created = projectService.createProject(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Project created successfully", created));
    }

    @Operation(summary = "List all projects", description = "Screen 3.2.2 — Retrieve all projects with SP Done/Total.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<ProjectResponse>>> getAllProjects() {
        return ResponseEntity.ok(ApiResponse.success(projectService.getAllProjects()));
    }

    @Operation(summary = "Get project by ID", description = "Retrieve a project with its milestones.")
    @GetMapping("/{projectId}")
    public ResponseEntity<ApiResponse<ProjectResponse>> getProject(
            @PathVariable Integer projectId) {

        return ResponseEntity.ok(ApiResponse.success(projectService.getProjectById(projectId)));
    }

    @Operation(summary = "Update project", description = "Screen 3.2.3 — Update project details.")
    @PutMapping("/{projectId}")
    public ResponseEntity<ApiResponse<ProjectResponse>> updateProject(
            @PathVariable Integer projectId,
            @RequestBody UpdateProjectRequest request) {

        ProjectResponse updated = projectService.updateProject(projectId, request);
        return ResponseEntity.ok(ApiResponse.success("Project updated successfully", updated));
    }

    // ── Milestone Endpoints ──────────────────────────────────────────

    @Operation(summary = "List project milestones", description = "Screen 3.2.4 — List all milestones for a project.")
    @GetMapping("/{projectId}/milestones")
    public ResponseEntity<ApiResponse<List<Milestone>>> getMilestones(
            @PathVariable Integer projectId) {

        return ResponseEntity.ok(ApiResponse.success(projectService.getMilestones(projectId)));
    }

    @Operation(summary = "Add milestone", description = "Screen 3.2.4 — Add a milestone to a project.")
    @PostMapping("/{projectId}/milestones")
    public ResponseEntity<ApiResponse<Milestone>> addMilestone(
            @PathVariable Integer projectId,
            @Valid @RequestBody CreateMilestoneRequest request) {

        Milestone created = projectService.addMilestone(projectId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Milestone added successfully", created));
    }

    @Operation(summary = "Update milestone", description = "Screen 3.2.4 — Update a milestone's status, title, or story points.")
    @PutMapping("/{projectId}/milestones/{milestoneId}")
    public ResponseEntity<ApiResponse<Milestone>> updateMilestone(
            @PathVariable Integer projectId,
            @PathVariable Integer milestoneId,
            @RequestBody UpdateMilestoneRequest request) {

        Milestone updated = projectService.updateMilestone(projectId, milestoneId, request);
        return ResponseEntity.ok(ApiResponse.success("Milestone updated successfully", updated));
    }

    @Operation(summary = "Delete milestone", description = "Remove a milestone from a project.")
    @DeleteMapping("/{projectId}/milestones/{milestoneId}")
    public ResponseEntity<ApiResponse<Void>> deleteMilestone(
            @PathVariable Integer projectId,
            @PathVariable Integer milestoneId) {

        projectService.deleteMilestone(projectId, milestoneId);
        return ResponseEntity.ok(ApiResponse.success("Milestone deleted"));
    }
}
