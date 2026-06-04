package com.prm.domain.repository;

import com.prm.domain.model.Timesheet;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Port interface for Timesheet storage operations.
 */
public interface TimesheetRepository {

    Timesheet save(Timesheet timesheet);

    Optional<Timesheet> findById(Integer timesheetId);

    /**
     * Find all timesheets submitted by a specific employee.
     */
    List<Timesheet> findByEmployeeId(Integer employeeId);

    /**
     * Find the timesheet for a specific employee and week.
     * Used for duplicate submission checks.
     */
    Optional<Timesheet> findByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart);

    /**
     * Find all timesheets for employees allocated to projects
     * managed by the given manager, for a specific week.
     */
    List<Timesheet> findByManagerIdAndWeekStart(Integer managerId, LocalDate weekStart);

    /**
     * Check whether a timesheet already exists for an employee in a given week.
     */
    boolean existsByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart);

    /**
     * Find timesheets for a batch of employees for a specific week.
     * Used by the Manager's team timesheets view (Screen 4.4) to load all
     * team member timesheets in a single query.
     */
    List<Timesheet> findByEmployeeIdsAndWeekStart(List<Integer> employeeIds, LocalDate weekStart);

    /**
     * Find timesheets submitted by an employee on or after the given date.
     * Used to aggregate recent activity tags for the dashboard drill-down.
     */
    List<Timesheet> findByEmployeeIdSince(Integer employeeId, LocalDate since);

    /**
     * Find all timesheets for a specific week across all employees.
     * Used by the scheduler to identify who submitted and who missed.
     */
    List<Timesheet> findByWeekStart(LocalDate weekStart);
}
