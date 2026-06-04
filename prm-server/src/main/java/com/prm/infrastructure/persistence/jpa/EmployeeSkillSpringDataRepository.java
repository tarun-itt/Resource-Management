package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.EmployeeSkillJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the employee_skills join table.
 */
@Repository
public interface EmployeeSkillSpringDataRepository
        extends JpaRepository<EmployeeSkillJpaEntity, EmployeeSkillJpaEntity.EmployeeSkillId> {

    List<EmployeeSkillJpaEntity> findByEmployeeId(Integer employeeId);

    void deleteByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);

    boolean existsByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);
}
