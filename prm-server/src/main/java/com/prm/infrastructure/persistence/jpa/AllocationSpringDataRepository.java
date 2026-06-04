package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.AllocationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA repository for the allocations table.
 */
@Repository
public interface AllocationSpringDataRepository extends JpaRepository<AllocationJpaEntity, Integer> {

    List<AllocationJpaEntity> findByEmployeeIdAndIsActiveTrue(Integer employeeId);

    List<AllocationJpaEntity> findByProjectIdAndIsActiveTrue(Integer projectId);

    List<AllocationJpaEntity> findByIsActiveTrue();

    /**
     * Sums the utilisation percentage of all active allocations for a given
     * employee that overlap with the specified date range.
     * Two date ranges overlap when: existing.fromDate <= newToDate AND existing.toDate >= newFromDate.
     *
     * @return the sum, or null if no overlapping allocations exist.
     */
    @Query("SELECT COALESCE(SUM(allocation.utilisationPercentage), 0) " +
           "FROM AllocationJpaEntity allocation " +
           "WHERE allocation.employeeId = :employeeId " +
           "  AND allocation.isActive = true " +
           "  AND allocation.fromDate <= :toDate " +
           "  AND allocation.toDate >= :fromDate")
    Integer sumOverlappingUtilisation(
            @Param("employeeId") Integer employeeId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    /**
     * Find all allocations for an employee that overlapped with a date range,
     * regardless of the isActive flag. Used for timesheet week validation.
     */
    @Query("SELECT a FROM AllocationJpaEntity a " +
           "WHERE a.employeeId = :employeeId " +
           "  AND a.fromDate <= :to AND a.toDate >= :from")
    List<AllocationJpaEntity> findByEmployeeIdAndDateRange(
            @Param("employeeId") Integer employeeId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /**
     * Find all active allocations that cover a specific date.
     * Used by the scheduler to determine which employees are ALLOCATED vs BENCH.
     */
    @Query("SELECT a FROM AllocationJpaEntity a " +
           "WHERE a.isActive = true " +
           "  AND a.fromDate <= :date AND a.toDate >= :date")
    List<AllocationJpaEntity> findAllActiveOnDate(@Param("date") LocalDate date);
}
