package com.prm.application.controller;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.CreateAllocationRequest;
import com.prm.application.service.AllocationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * Admin REST endpoints for managing resource allocations.
 *
 * GET  /api/admin/allocations                          → List all active allocations
 * GET  /api/admin/allocations?employeeId={id}          → Filter by employee
 * GET  /api/admin/allocations?projectId={id}           → Filter by project
 * POST /api/admin/allocations                          → Create allocation (with 100% cap check)
 * PUT  /api/admin/allocations/{id}/end                 → End (deactivate) an allocation
 */
@Tag(name = "Admin – Allocations", description = "Manage resource allocations (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/allocations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAllocationController {

    private final AllocationService allocationService;

    public AdminAllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @Operation(summary = "List all allocations", description = "Screen 3.3 — Retrieve active allocations. Filterable by employeeId or projectId.")
    @GetMapping
    public ResponseEntity<ApiResponse<List<AllocationResponse>>> getAllAllocations(
            @RequestParam(required = false) Integer employeeId,
            @RequestParam(required = false) Integer projectId) {

        List<AllocationResponse> result;

        if (employeeId != null) {
            result = allocationService.getAllocationsByEmployee(employeeId);
        } else if (projectId != null) {
            result = allocationService.getAllocationsByProject(projectId);
        } else {
            result = allocationService.getAllAllocations();
        }

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @Operation(summary = "Create allocation", description = "Allocate an employee to a project. Enforces 100% total utilisation cap.")
    @PostMapping
    public ResponseEntity<ApiResponse<AllocationResponse>> createAllocation(
            @Valid @RequestBody CreateAllocationRequest request) {

        AllocationResponse created = allocationService.createAllocation(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Allocation created successfully", created));
    }

    @Operation(summary = "End allocation", description = "Deactivate an active allocation.")
    @PutMapping("/{allocationId}/end")
    public ResponseEntity<ApiResponse<Void>> endAllocation(
            @PathVariable Integer allocationId) {

        allocationService.endAllocation(allocationId);
        return ResponseEntity.ok(ApiResponse.success("Allocation ended successfully"));
    }
}
