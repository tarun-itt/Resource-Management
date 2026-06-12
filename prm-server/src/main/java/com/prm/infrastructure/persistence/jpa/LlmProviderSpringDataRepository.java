package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.LlmProviderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Spring Data JPA repository for the {@code llm_providers} table.
 */
@Repository
public interface LlmProviderSpringDataRepository extends JpaRepository<LlmProviderJpaEntity, Integer> {

    Optional<LlmProviderJpaEntity> findByActiveTrue();

    Optional<LlmProviderJpaEntity> findByNameIgnoreCase(String name);

    @Modifying
    @Transactional
    @Query("UPDATE LlmProviderJpaEntity p SET p.active = FALSE")
    void deactivateAll();
}
