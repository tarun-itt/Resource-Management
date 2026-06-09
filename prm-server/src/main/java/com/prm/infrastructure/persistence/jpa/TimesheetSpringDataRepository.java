package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.TimesheetJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for the timesheets table.
 */
@Repository
public interface TimesheetSpringDataRepository extends JpaRepository<TimesheetJpaEntity, Integer> {

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries WHERE t.employeeId = :employeeId")
    List<TimesheetJpaEntity> findByEmployeeId(@Param("employeeId") Integer employeeId);

    Optional<TimesheetJpaEntity> findByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.employeeId = :employeeId AND t.weekStart = :weekStart")
    Optional<TimesheetJpaEntity> findByEmployeeIdAndWeekStartWithEntries(
            @Param("employeeId") Integer employeeId,
            @Param("weekStart") LocalDate weekStart);

    boolean existsByEmployeeIdAndWeekStart(Integer employeeId, LocalDate weekStart);

    /**
     * Find timesheets for a specific week where the employee is allocated
     * to at least one project managed by the given manager.
     */
    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.weekStart = :weekStart " +
           "  AND t.employeeId IN (" +
           "    SELECT DISTINCT allocation.employeeId " +
           "    FROM AllocationJpaEntity allocation " +
           "    JOIN ProjectJpaEntity project ON allocation.projectId = project.id " +
           "    WHERE project.managerId = :managerId " +
           "      AND allocation.isActive = true)")
    List<TimesheetJpaEntity> findByManagerIdAndWeekStart(
            @Param("managerId") Integer managerId,
            @Param("weekStart") LocalDate weekStart);

    /**
     * Find timesheets for a set of employees for a specific week.
     * Used for the Manager's team timesheets view.
     * JOIN FETCH entries to avoid LazyInitializationException when mapper reads them.
     */
    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.employeeId IN :employeeIds AND t.weekStart = :weekStart")
    List<TimesheetJpaEntity> findByEmployeeIdInAndWeekStart(
            @Param("employeeIds") List<Integer> employeeIds,
            @Param("weekStart") LocalDate weekStart);

    /**
     * Find all timesheets for an employee submitted on or after the given date.
     * Used to aggregate recent activity tags for the dashboard drill-down.
     */
    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.employeeId = :employeeId AND t.weekStart >= :since")
    List<TimesheetJpaEntity> findByEmployeeIdAndWeekStartGreaterThanEqual(
            @Param("employeeId") Integer employeeId,
            @Param("since") LocalDate since);

    /**
     * Find all timesheets for a specific week (across all employees).
     * Used by the scheduler to determine who submitted vs. missed.
     */
    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.weekStart = :weekStart")
    List<TimesheetJpaEntity> findByWeekStart(@Param("weekStart") LocalDate weekStart);
}
