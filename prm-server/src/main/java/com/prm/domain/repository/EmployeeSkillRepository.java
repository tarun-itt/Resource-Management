package com.prm.domain.repository;

import com.prm.domain.model.EmployeeSkill;

import java.util.List;

/**
 * Port interface for Employee-Skill association storage operations.
 */
public interface EmployeeSkillRepository {

    EmployeeSkill save(EmployeeSkill employeeSkill);

    /**
     * Find all skills assigned to a specific employee.
     */
    List<EmployeeSkill> findByEmployeeId(Integer employeeId);

    /**
     * Remove a specific skill from an employee's profile.
     */
    void deleteByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);

    /**
     * Check if the employee already has a specific skill assigned.
     */
    boolean existsByEmployeeIdAndSkillId(Integer employeeId, Integer skillId);
}
