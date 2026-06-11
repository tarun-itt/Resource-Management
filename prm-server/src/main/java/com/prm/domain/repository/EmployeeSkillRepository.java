package com.prm.domain.repository;

import com.prm.domain.model.EmployeeSkill;

import java.util.List;

/**
 * Port interface for Employee-Skill association storage operations.
 */
public interface EmployeeSkillRepository {

    EmployeeSkill save(EmployeeSkill employeeSkill);

    /**
     * Find all ACTIVE skills assigned to a specific employee.
     */
    List<EmployeeSkill> findByEmployeeId(Integer employeeId);

    /**
     * Soft-delete a skill association (sets is_active = false).
     * The row is retained for audit purposes.
     */
    void softDeleteByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);

    /**
     * Returns true if an ACTIVE skill association exists for this employee/skill pair.
     */
    boolean existsByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);
}
