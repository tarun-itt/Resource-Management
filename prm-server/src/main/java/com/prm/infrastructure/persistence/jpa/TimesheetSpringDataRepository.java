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

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries WHERE t.userId = :userId")
    List<TimesheetJpaEntity> findByUserId(@Param("userId") Integer userId);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries WHERE t.id = :id")
    Optional<TimesheetJpaEntity> findByIdWithEntries(@Param("id") Integer id);

    Optional<TimesheetJpaEntity> findByUserIdAndWeekStart(Integer userId, LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.userId = :userId AND t.weekStart = :weekStart")
    Optional<TimesheetJpaEntity> findByUserIdAndWeekStartWithEntries(
            @Param("userId") Integer userId,
            @Param("weekStart") LocalDate weekStart);

    boolean existsByUserIdAndWeekStart(Integer userId, LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.weekStart = :weekStart " +
           "  AND t.userId IN (" +
           "    SELECT DISTINCT a.userId " +
           "    FROM AllocationJpaEntity a " +
           "    JOIN ProjectJpaEntity p ON a.projectId = p.id " +
           "    WHERE p.managerId = :managerId " +
           "      AND a.isActive = true)")
    List<TimesheetJpaEntity> findByManagerIdAndWeekStart(
            @Param("managerId") Integer managerId,
            @Param("weekStart") LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.userId IN :userIds AND t.weekStart = :weekStart")
    List<TimesheetJpaEntity> findByUserIdInAndWeekStart(
            @Param("userIds") List<Integer> userIds,
            @Param("weekStart") LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.userId = :userId AND t.weekStart >= :since")
    List<TimesheetJpaEntity> findByUserIdAndWeekStartGreaterThanEqual(
            @Param("userId") Integer userId,
            @Param("since") LocalDate since);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.weekStart = :weekStart")
    List<TimesheetJpaEntity> findByWeekStart(@Param("weekStart") LocalDate weekStart);

    @Query("SELECT DISTINCT t FROM TimesheetJpaEntity t LEFT JOIN FETCH t.entries " +
           "WHERE t.status = 'MISSED' AND t.weekStart = :weekStart AND t.reminderCount = :reminderCount")
    List<TimesheetJpaEntity> findMissedByWeekStartAndReminderCount(
            @Param("weekStart") LocalDate weekStart,
            @Param("reminderCount") int reminderCount);
}
