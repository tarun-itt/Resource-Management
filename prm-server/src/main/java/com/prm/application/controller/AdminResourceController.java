package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.AssignManagerRequest;
import com.prm.application.dto.AssignSkillRequest;
import com.prm.application.dto.UpdateResourceRequest;
import com.prm.application.service.ResourceService;
import com.prm.domain.model.Resource;
import com.prm.domain.model.UserSkill;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin REST endpoints for managing employee profiles and skills.
 *
 * GET    /api/admin/employees                              → List all employees
 * GET    /api/admin/employees/{id}                         → Get employee by ID
 * PUT    /api/admin/employees/{id}                         → Update employee
 * PUT    /api/admin/employees/{id}/deactivate              → Deactivate employee
 * PUT    /api/admin/employees/{id}/assign-manager          → Assign manager
 * GET    /api/admin/employees/{id}/skills                  → List employee skills
 * POST   /api/admin/employees/{id}/skills                  → Add/update skill
 * DELETE /api/admin/employees/{id}/skills/{skillId}        → Remove skill
 */
@Tag(name = "Admin – Employees", description = "Manage employee profiles and skills (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/employees")
@PreAuthorize("hasRole('ADMIN')")
public class AdminResourceController {

    private final ResourceService employeeService;

    public AdminResourceController(ResourceService employeeService) {
        this.employeeService = employeeService;
    }

    @Operation(summary = "List all employees", description = "Screen 3.1.1 — Retrieve all employees. Filterable by status and department.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<Resource>>> getAllEmployees(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String department) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.getAllEmployees(status, department)));
    }

    @Operation(summary = "Get employee by ID", description = "Retrieve a single employee profile by ID.")
    @GetMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Resource>> getEmployee(@PathVariable Integer employeeId) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.getEmployeeById(employeeId)));
    }

    @Operation(summary = "Update employee profile", description = "Screen 3.1.2 — Update an employee's profile details.")
    @PutMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Resource>> updateEmployee(
            @PathVariable Integer employeeId,
            @RequestBody UpdateResourceRequest request) {

        Resource updated = employeeService.updateEmployee(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success("Employee profile updated", updated));
    }

    @Operation(summary = "Deactivate employee", description = "Soft-delete an employee profile.")
    @PutMapping("/{employeeId}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateEmployee(@PathVariable Integer employeeId) {
        employeeService.deactivateEmployee(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Employee deactivated"));
    }

    @Operation(summary = "Assign manager", description = "Screen 3.1.4 — Assign a manager to an employee.")
    @PutMapping("/{employeeId}/assign-manager")
    public ResponseEntity<ApiResponse<Resource>> assignManager(
            @PathVariable Integer employeeId,
            @Valid @RequestBody AssignManagerRequest request) {

        Resource updated = employeeService.assignManager(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success("Manager assigned successfully", updated));
    }

    // ── Skill Management ──────────────────────────────────────────────

    @Operation(summary = "List employee skills", description = "Screen 3.1.3 — Retrieve all skills assigned to an employee.")
    @GetMapping("/{employeeId}/skills")
    public ResponseEntity<ApiResponse<List<UserSkill>>> getSkills(
            @PathVariable Integer employeeId) {

        return ResponseEntity.ok(ApiResponse.success(employeeService.getEmployeeSkills(employeeId)));
    }

    @Operation(summary = "Add or update employee skill", description = "Screen 3.1.3 — Assign a skill or update its proficiency level (upsert).")
    @PostMapping("/{employeeId}/skills")
    public ResponseEntity<ApiResponse<UserSkill>> addOrUpdateSkill(
            @PathVariable Integer employeeId,
            @Valid @RequestBody AssignSkillRequest request) {

        UserSkill result = employeeService.assignOrUpdateSkill(employeeId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Skill assigned successfully", result));
    }

    @Operation(summary = "Remove employee skill", description = "Screen 3.1.3 — Remove a skill from an employee's profile.")
    @DeleteMapping("/{employeeId}/skills/{skillId}")
    public ResponseEntity<ApiResponse<Void>> removeSkill(
            @PathVariable Integer employeeId,
            @PathVariable Integer skillId) {

        employeeService.removeSkill(employeeId, skillId);
        return ResponseEntity.ok(ApiResponse.success("Skill removed"));
    }
}
