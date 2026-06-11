package com.prm.domain.repository;

import com.prm.domain.model.EmployeeSkill;

import java.util.List;

/**
 * Port interface for user-skill association storage operations.
 */
public interface EmployeeSkillRepository {

    EmployeeSkill save(EmployeeSkill employeeSkill);

    List<EmployeeSkill> findByUserId(Integer userId);

    void softDeleteByUserIdAndSkillId(Integer userId, Integer skillId);

    boolean existsByUserIdAndSkillId(Integer userId, Integer skillId);
}
