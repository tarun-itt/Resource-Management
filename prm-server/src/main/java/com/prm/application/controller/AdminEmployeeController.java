package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.AssignManagerRequest;
import com.prm.application.dto.AssignSkillRequest;
import com.prm.application.dto.UpdateEmployeeRequest;
import com.prm.application.service.EmployeeService;
import com.prm.domain.model.Employee;
import com.prm.domain.model.EmployeeSkill;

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
@RestController
@RequestMapping("/api/admin/employees")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEmployeeController {

    private final EmployeeService employeeService;

    public AdminEmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * Screen 3.1.1 — View All Employees.
     * Optional query params: ?status=BENCH|ALLOCATED  ?department=Engineering
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<Employee>>> getAllEmployees(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String department) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.getAllEmployees(status, department)));
    }

    /**
     * Get a single employee profile by ID.
     */
    @GetMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Employee>> getEmployee(@PathVariable Integer employeeId) {
        return ResponseEntity.ok(ApiResponse.success(employeeService.getEmployeeById(employeeId)));
    }

    /**
     * Screen 3.1.2 — Update Employee Profile.
     */
    @PutMapping("/{employeeId}")
    public ResponseEntity<ApiResponse<Employee>> updateEmployee(
            @PathVariable Integer employeeId,
            @RequestBody UpdateEmployeeRequest request) {

        Employee updated = employeeService.updateEmployee(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success("Employee profile updated", updated));
    }

    /**
     * Deactivate an employee profile (soft delete).
     */
    @PutMapping("/{employeeId}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateEmployee(@PathVariable Integer employeeId) {
        employeeService.deactivateEmployee(employeeId);
        return ResponseEntity.ok(ApiResponse.success("Employee deactivated"));
    }

    /**
     * Screen 3.1.4 — Assign Manager.
     * Sets the manager_id on the employee record.
     */
    @PutMapping("/{employeeId}/assign-manager")
    public ResponseEntity<ApiResponse<Employee>> assignManager(
            @PathVariable Integer employeeId,
            @Valid @RequestBody AssignManagerRequest request) {

        Employee updated = employeeService.assignManager(employeeId, request);
        return ResponseEntity.ok(ApiResponse.success("Manager assigned successfully", updated));
    }

    // ── Skill Management ──────────────────────────────────────────────

    /**
     * Screen 3.1.3 — List skills for an employee.
     */
    @GetMapping("/{employeeId}/skills")
    public ResponseEntity<ApiResponse<List<EmployeeSkill>>> getSkills(
            @PathVariable Integer employeeId) {

        return ResponseEntity.ok(ApiResponse.success(employeeService.getEmployeeSkills(employeeId)));
    }

    /**
     * Screen 3.1.3 — Add a skill or update proficiency level.
     * Upsert behaviour: if the skill is already assigned, proficiency is updated.
     */
    @PostMapping("/{employeeId}/skills")
    public ResponseEntity<ApiResponse<EmployeeSkill>> addOrUpdateSkill(
            @PathVariable Integer employeeId,
            @Valid @RequestBody AssignSkillRequest request) {

        EmployeeSkill result = employeeService.assignOrUpdateSkill(employeeId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Skill assigned successfully", result));
    }

    /**
     * Screen 3.1.3 — Remove a skill from an employee's profile.
     */
    @DeleteMapping("/{employeeId}/skills/{skillId}")
    public ResponseEntity<ApiResponse<Void>> removeSkill(
            @PathVariable Integer employeeId,
            @PathVariable Integer skillId) {

        employeeService.removeSkill(employeeId, skillId);
        return ResponseEntity.ok(ApiResponse.success("Skill removed"));
    }
}
