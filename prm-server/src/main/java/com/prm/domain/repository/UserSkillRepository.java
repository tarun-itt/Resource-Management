package com.prm.domain.repository;

import com.prm.domain.model.UserSkill;

import java.util.List;

/**
 * Port interface for user-skill association storage operations.
 */
public interface UserSkillRepository {

    UserSkill save(UserSkill employeeSkill);

    List<UserSkill> findByUserId(Integer userId);

    void softDeleteByUserIdAndSkillId(Integer userId, Integer skillId);

    boolean existsByUserIdAndSkillId(Integer userId, Integer skillId);
}
