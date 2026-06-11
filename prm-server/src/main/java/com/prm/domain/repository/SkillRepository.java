package com.prm.domain.repository;

import com.prm.domain.model.Skill;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Skill storage operations.
 */
public interface SkillRepository {

    Skill save(Skill skill);

    Optional<Skill> findById(Integer skillId);

    Optional<Skill> findByName(String name);

    List<Skill> findAll();

    boolean existsByName(String name);
}
