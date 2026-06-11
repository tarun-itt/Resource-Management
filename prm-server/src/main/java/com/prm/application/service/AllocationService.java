package com.prm.application.service;

import com.prm.application.dto.AllocationResponse;
import com.prm.application.dto.CreateAllocationRequest;
import com.prm.domain.exception.BusinessRuleViolationException;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.Allocation;
import com.prm.domain.model.Employee;
import com.prm.domain.model.Project;
import com.prm.domain.model.enums.EmployeeStatus;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.domain.repository.AllocationRepository;
import com.prm.domain.repository.EmployeeRepository;
import com.prm.domain.repository.ProjectRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for resource allocation management.
 * Enforces the core business rule: total overlapping utilisation ≤ 100%.
 * Covers Screen 3.3 (Admin view) and is shared with Manager flows (Day 4).
 */
@Service
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final EmployeeRepository employeeRepository;
    private final ProjectRepository projectRepository;

    public AllocationService(AllocationRepository allocationRepository,
                              EmployeeRepository employeeRepository,
                              ProjectRepository projectRepository) {
        this.allocationRepository = allocationRepository;
        this.employeeRepository = employeeRepository;
        this.projectRepository = projectRepository;
    }

    // ── Admin View ───────────────────────────────────────────────────

    /**
     * Screen 3.3 — List all active allocations (enriched with names).
     */
    public List<AllocationResponse> getAllAllocations() {
        return allocationRepository.findAllActive().stream()
                .map(this::buildAllocationResponse)
                .collect(Collectors.toList());
    }

    /**
     * List active allocations for a specific employee.
     */
    public List<AllocationResponse> getAllocationsByEmployee(Integer employeeId) {
        employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", String.valueOf(employeeId)));
        return allocationRepository.findActiveByEmployeeId(employeeId).stream()
                .map(this::buildAllocationResponse)
                .collect(Collectors.toList());
    }

    /**
     * List active allocations for a specific project.
     */
    public List<AllocationResponse> getAllocationsByProject(Integer projectId) {
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", String.valueOf(projectId)));
        return allocationRepository.findActiveByProjectId(projectId).stream()
                .map(this::buildAllocationResponse)
                .collect(Collectors.toList());
    }

    // ── Allocation Lifecycle ─────────────────────────────────────────

    /**
     * Create a new resource allocation.
     *
     * Business rules enforced:
     * 1. Employee must exist and be active.
     * 2. Project must exist and be in ACTIVE or PLANNED status.
     * 3. fromDate must be before toDate.
     * 4. Total overlapping utilisation (existing + new) must not exceed 100%.
     */
    public AllocationResponse createAllocation(CreateAllocationRequest request) {
        // Rule 1: Employee must exist and be active
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee",
                        String.valueOf(request.getEmployeeId())));
        if (!employee.isActive()) {
            throw new BusinessRuleViolationException("EMPLOYEE_INACTIVE",
                    "Cannot allocate an inactive employee");
        }

        // Rule 2: Project must exist and be in an allocatable status
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Project",
                        String.valueOf(request.getProjectId())));
        if (project.getStatus() != ProjectStatus.ACTIVE && project.getStatus() != ProjectStatus.PLANNED) {
            throw new BusinessRuleViolationException("PROJECT_NOT_ALLOCATABLE",
                    "Allocations can only be created for ACTIVE or PLANNED projects");
        }

        // Rule 3: fromDate must be before toDate
        if (!request.getFromDate().isBefore(request.getToDate())) {
            throw new BusinessRuleViolationException("INVALID_DATE_RANGE",
                    "fromDate must be before toDate");
        }

        // Rule 4: Total overlapping utilisation must not exceed 100%
        int existingUtilisation = allocationRepository.calculateOverlappingUtilisation(
                request.getEmployeeId(), request.getFromDate(), request.getToDate());
        if (existingUtilisation + request.getUtilisationPercentage() > 100) {
            throw new BusinessRuleViolationException("UTILISATION_EXCEEDED",
                    String.format(
                            "Allocation would exceed 100%% utilisation. "
                            + "Current overlapping utilisation: %d%%, requested: %d%%.",
                            existingUtilisation, request.getUtilisationPercentage()));
        }

        Allocation allocation = new Allocation();
        allocation.setEmployeeId(request.getEmployeeId());
        allocation.setProjectId(request.getProjectId());
        allocation.setUtilisationPercentage(request.getUtilisationPercentage());
        allocation.setFromDate(request.getFromDate());
        allocation.setToDate(request.getToDate());
        allocation.setActive(true);

        Allocation saved = allocationRepository.save(allocation);
        return buildAllocationResponse(saved);
    }

    /**
     * End (deactivate) an active allocation.
     *
     * Sets toDate to today if it extends into the future, then immediately
     * recomputes the employee's BENCH/ALLOCATED status so dashboards reflect
     * the change without waiting for the hourly scheduler.
     */
    @Transactional
    public void endAllocation(Integer allocationId) {
        Allocation allocation = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation",
                        String.valueOf(allocationId)));
        if (!allocation.isActive()) {
            throw new BusinessRuleViolationException("ALLOCATION_ALREADY_ENDED",
                    "This allocation has already been ended");
        }

        LocalDate today = LocalDate.now();
        allocation.setActive(false);
        if (allocation.getToDate().isAfter(today)) {
            allocation.setToDate(today);
        }
        allocationRepository.save(allocation);

        // Immediately recompute the employee's status rather than waiting
        // for the next hourly scheduler run.
        recomputeEmployeeStatus(allocation.getEmployeeId(), today);
    }

    // ── Private Helpers ──────────────────────────────────────────────

    /**
     * Recompute a single employee's BENCH/ALLOCATED status based on whether
     * they have any active allocation covering the given date.
     */
    private void recomputeEmployeeStatus(Integer employeeId, LocalDate date) {
        employeeRepository.findById(employeeId).ifPresent(employee -> {
            if (!employee.isActive()) return;
            boolean hasActiveAllocation = !allocationRepository
                    .findAllActiveByDate(date)
                    .stream()
                    .filter(a -> employeeId.equals(a.getEmployeeId()))
                    .toList()
                    .isEmpty();
            EmployeeStatus correctStatus = hasActiveAllocation
                    ? EmployeeStatus.ALLOCATED
                    : EmployeeStatus.BENCH;
            if (employee.getStatus() != correctStatus) {
                employee.setStatus(correctStatus);
                employeeRepository.save(employee);
            }
        });
    }

    private AllocationResponse buildAllocationResponse(Allocation allocation) {
        AllocationResponse response = new AllocationResponse();
        response.setAllocationId(allocation.getAllocationId());
        response.setEmployeeId(allocation.getEmployeeId());
        response.setProjectId(allocation.getProjectId());
        response.setUtilisationPercentage(allocation.getUtilisationPercentage());
        response.setFromDate(allocation.getFromDate());
        response.setToDate(allocation.getToDate());
        response.setActive(allocation.isActive());

        // Enrich with employee name
        employeeRepository.findById(allocation.getEmployeeId())
                .ifPresent(e -> response.setEmployeeName(e.getFullName()));

        // Enrich with project name
        projectRepository.findById(allocation.getProjectId())
                .ifPresent(p -> response.setProjectName(p.getName()));

        return response;
    }
}
