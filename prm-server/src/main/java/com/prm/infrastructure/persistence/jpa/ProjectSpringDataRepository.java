package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.ProjectJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the projects table.
 */
@Repository
public interface ProjectSpringDataRepository extends JpaRepository<ProjectJpaEntity, Integer> {

    List<ProjectJpaEntity> findByManagerId(Integer managerId);

    @Query("SELECT p FROM ProjectJpaEntity p WHERE p.status = 'ACTIVE' AND p.health = 'AT_RISK' AND p.atRiskNotifiedAt IS NULL")
    List<ProjectJpaEntity> findActiveAtRiskUnnotified();
}
