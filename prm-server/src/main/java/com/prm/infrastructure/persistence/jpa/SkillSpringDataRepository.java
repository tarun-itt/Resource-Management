package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.SkillJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for the skills table.
 */
@Repository
public interface SkillSpringDataRepository extends JpaRepository<SkillJpaEntity, Integer> {

    Optional<SkillJpaEntity> findByName(String name);

    boolean existsByName(String name);
}
