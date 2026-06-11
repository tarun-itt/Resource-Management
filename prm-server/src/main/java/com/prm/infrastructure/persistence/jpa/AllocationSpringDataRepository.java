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

    List<AllocationJpaEntity> findByUserIdAndIsActiveTrue(Integer userId);

    List<AllocationJpaEntity> findByProjectIdAndIsActiveTrue(Integer projectId);

    List<AllocationJpaEntity> findByIsActiveTrue();

    @Query("SELECT COALESCE(SUM(a.utilisationPercentage), 0) " +
           "FROM AllocationJpaEntity a " +
           "WHERE a.userId = :userId " +
           "  AND a.isActive = true " +
           "  AND a.fromDate <= :toDate " +
           "  AND a.toDate >= :fromDate")
    Integer sumOverlappingUtilisation(
            @Param("userId") Integer userId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query("SELECT a FROM AllocationJpaEntity a " +
           "WHERE a.userId = :userId " +
           "  AND a.fromDate <= :to AND a.toDate >= :from")
    List<AllocationJpaEntity> findByUserIdAndDateRange(
            @Param("userId") Integer userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("SELECT a FROM AllocationJpaEntity a " +
           "WHERE a.isActive = true " +
           "  AND a.fromDate <= :date AND a.toDate >= :date")
    List<AllocationJpaEntity> findAllActiveOnDate(@Param("date") LocalDate date);
}
