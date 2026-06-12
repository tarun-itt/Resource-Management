package com.prm.domain.repository;

import com.prm.domain.model.Project;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for Project storage operations.
 */
public interface ProjectRepository {

    Project save(Project project);

    Optional<Project> findById(Integer projectId);

    List<Project> findAll();

    /**
     * Find all projects managed by a specific manager.
     */
    List<Project> findByManagerId(Integer managerId);

    /**
     * Return all ACTIVE projects whose health is AT_RISK and that have not yet
     * received an at-risk notification (at_risk_notified_at IS NULL).
     */
    List<Project> findActiveAtRiskUnnotified();
}
