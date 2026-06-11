package com.prm.domain.repository;

import com.prm.domain.model.Milestone;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Milestone storage operations.
 */
public interface MilestoneRepository {

    Milestone save(Milestone milestone);

    Optional<Milestone> findById(Integer milestoneId);

    /**
     * Find all ACTIVE milestones belonging to a specific project.
     */
    List<Milestone> findByProjectId(Integer projectId);

    /**
     * Soft-delete a milestone (sets is_active = false).
     * The record is retained for audit purposes.
     */
    void softDeleteById(Integer milestoneId);
}
