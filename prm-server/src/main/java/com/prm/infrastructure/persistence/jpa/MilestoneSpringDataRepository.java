package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.MilestoneJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the milestones table.
 */
@Repository
public interface MilestoneSpringDataRepository extends JpaRepository<MilestoneJpaEntity, Integer> {

    /** Return only active milestones for a project. */
    List<MilestoneJpaEntity> findByProjectIdAndIsActiveTrue(Integer projectId);

    /** Soft-delete: mark the milestone inactive instead of removing it. */
    @Modifying
    @Query("UPDATE MilestoneJpaEntity m SET m.isActive = false WHERE m.id = :milestoneId")
    void softDeleteById(@Param("milestoneId") Integer milestoneId);
}
