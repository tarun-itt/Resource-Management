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

    List<Timesheet> findByUserId(Integer userId);

    Optional<Timesheet> findByUserIdAndWeekStart(Integer userId, LocalDate weekStart);

    List<Timesheet> findByManagerIdAndWeekStart(Integer managerId, LocalDate weekStart);

    boolean existsByUserIdAndWeekStart(Integer userId, LocalDate weekStart);

    List<Timesheet> findByUserIdsAndWeekStart(List<Integer> userIds, LocalDate weekStart);

    List<Timesheet> findByUserIdSince(Integer userId, LocalDate since);

    List<Timesheet> findByWeekStart(LocalDate weekStart);

    /**
     * Find MISSED timesheets for a given week that have exactly the given
     * reminder count. Used by the scheduler to send Reminder 2 and freeze.
     */
    List<Timesheet> findMissedByWeekStartAndReminderCount(LocalDate weekStart, int reminderCount);
}
