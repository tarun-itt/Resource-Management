package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Project;
import com.prm.domain.model.enums.ProjectHealth;
import com.prm.domain.model.enums.ProjectStatus;
import com.prm.infrastructure.persistence.entity.ProjectJpaEntity;

/**
 * Converts between the domain Project model and the ProjectJpaEntity.
 */
public final class ProjectMapper {

    private ProjectMapper() {
    }

    public static Project toDomain(ProjectJpaEntity jpaEntity) {
        Project project = new Project();
        project.setProjectId(jpaEntity.getId());
        project.setManagerId(jpaEntity.getManagerId());
        project.setName(jpaEntity.getName());
        project.setDescription(jpaEntity.getDescription());
        project.setStartDate(jpaEntity.getStartDate());
        project.setEndDate(jpaEntity.getEndDate());
        project.setStatus(ProjectStatus.valueOf(jpaEntity.getStatus()));
        project.setHealth(ProjectHealth.valueOf(jpaEntity.getHealth()));
        project.setTotalStoryPoints(jpaEntity.getTotalStoryPoints());
        project.setAtRiskNotifiedAt(jpaEntity.getAtRiskNotifiedAt());
        return project;
    }

    public static ProjectJpaEntity toJpaEntity(Project domainModel) {
        ProjectJpaEntity jpaEntity = new ProjectJpaEntity();
        jpaEntity.setId(domainModel.getProjectId());
        jpaEntity.setManagerId(domainModel.getManagerId());
        jpaEntity.setName(domainModel.getName());
        jpaEntity.setDescription(domainModel.getDescription());
        jpaEntity.setStartDate(domainModel.getStartDate());
        jpaEntity.setEndDate(domainModel.getEndDate());
        jpaEntity.setStatus(domainModel.getStatus().name());
        jpaEntity.setHealth(domainModel.getHealth().name());
        jpaEntity.setTotalStoryPoints(domainModel.getTotalStoryPoints());
        jpaEntity.setAtRiskNotifiedAt(domainModel.getAtRiskNotifiedAt());
        return jpaEntity;
    }
}
