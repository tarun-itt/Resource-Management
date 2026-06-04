package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.MilestoneJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the milestones table.
 */
@Repository
public interface MilestoneSpringDataRepository extends JpaRepository<MilestoneJpaEntity, Integer> {

    List<MilestoneJpaEntity> findByProjectId(Integer projectId);
}
