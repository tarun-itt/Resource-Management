package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Milestone;
import com.prm.domain.model.enums.MilestoneStatus;
import com.prm.infrastructure.persistence.entity.MilestoneJpaEntity;

/**
 * Converts between the domain Milestone model and the MilestoneJpaEntity.
 */
public final class MilestoneMapper {

    private MilestoneMapper() {
    }

    public static Milestone toDomain(MilestoneJpaEntity jpaEntity) {
        Milestone milestone = new Milestone();
        milestone.setMilestoneId(jpaEntity.getId());
        milestone.setProjectId(jpaEntity.getProjectId());
        milestone.setTitle(jpaEntity.getTitle());
        milestone.setDueDate(jpaEntity.getDueDate());
        milestone.setStoryPoints(jpaEntity.getStoryPoints());
        milestone.setStatus(MilestoneStatus.valueOf(jpaEntity.getStatus()));
        milestone.setActive(jpaEntity.isActive());
        return milestone;
    }

    public static MilestoneJpaEntity toJpaEntity(Milestone domainModel) {
        MilestoneJpaEntity jpaEntity = new MilestoneJpaEntity();
        jpaEntity.setId(domainModel.getMilestoneId());
        jpaEntity.setProjectId(domainModel.getProjectId());
        jpaEntity.setTitle(domainModel.getTitle());
        jpaEntity.setDueDate(domainModel.getDueDate());
        jpaEntity.setStoryPoints(domainModel.getStoryPoints());
        jpaEntity.setStatus(domainModel.getStatus().name());
        jpaEntity.setActive(domainModel.isActive());
        return jpaEntity;
    }
}
