package com.prm.domain.repository;

import com.prm.domain.model.Allocation;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port interface for Allocation storage operations.
 */
public interface AllocationRepository {

    Allocation save(Allocation allocation);

    Optional<Allocation> findById(Integer allocationId);

    /**
     * Find all active allocations for a specific employee.
     */
    List<Allocation> findActiveByEmployeeId(Integer employeeId);

    /**
     * Find all active allocations on a specific project.
     */
    List<Allocation> findActiveByProjectId(Integer projectId);

    /**
     * Find all allocations in the system (for admin view).
     */
    List<Allocation> findAllActive();

    /**
     * Calculate the total utilisation percentage for an employee across
     * all active allocations that overlap with the given date range.
     * This is used to enforce the 100% cap rule.
     *
     * @param employeeId  the employee to check
     * @param fromDate    start of the proposed allocation period
     * @param toDate      end of the proposed allocation period
     * @return total overlapping utilisation percentage (0 if none)
     */
    int calculateOverlappingUtilisation(Integer employeeId, LocalDate fromDate, LocalDate toDate);

    /**
     * Find all allocations for an employee (active or not) that overlapped
     * with the given date range. Used to determine which projects an employee
     * was working on during a specific week for timesheet validation.
     */
    List<Allocation> findByEmployeeIdOverlappingDates(Integer employeeId, LocalDate from, LocalDate to);

    /**
     * Find all currently active allocations for all employees.
     * Used by the scheduler to recompute employee statuses.
     */
    List<Allocation> findAllActiveByDate(LocalDate date);
}
