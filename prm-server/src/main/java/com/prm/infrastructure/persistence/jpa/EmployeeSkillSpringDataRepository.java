package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.EmployeeSkillJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Spring Data JPA repository for the employee_skills join table.
 */
@Repository
public interface EmployeeSkillSpringDataRepository
        extends JpaRepository<EmployeeSkillJpaEntity, EmployeeSkillJpaEntity.EmployeeSkillId> {

    /** Return only active skills for an employee. */
    List<EmployeeSkillJpaEntity> findByEmployeeIdAndIsActiveTrue(Integer employeeId);

    /** Soft-delete: mark the row inactive instead of removing it. */
    @Modifying
    @Query("UPDATE EmployeeSkillJpaEntity e SET e.isActive = false "
         + "WHERE e.employeeId = :employeeId AND e.skillId = :skillId")
    void softDeleteByEmployeeIdAndSkillId(
            @Param("employeeId") Integer employeeId,
            @Param("skillId") Integer skillId);

    boolean existsByEmployeeIdAndSkillIdAndIsActiveTrue(Integer employeeId, Integer skillId);
}
