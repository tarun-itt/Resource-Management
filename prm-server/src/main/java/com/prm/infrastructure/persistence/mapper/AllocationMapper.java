package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Allocation;
import com.prm.infrastructure.persistence.entity.AllocationJpaEntity;

/**
 * Converts between the domain Allocation model and the AllocationJpaEntity.
 */
public final class AllocationMapper {

    private AllocationMapper() {
    }

    public static Allocation toDomain(AllocationJpaEntity jpaEntity) {
        Allocation allocation = new Allocation();
        allocation.setAllocationId(jpaEntity.getId());
        allocation.setEmployeeId(jpaEntity.getEmployeeId());
        allocation.setProjectId(jpaEntity.getProjectId());
        allocation.setUtilisationPercentage(jpaEntity.getUtilisationPercentage());
        allocation.setFromDate(jpaEntity.getFromDate());
        allocation.setToDate(jpaEntity.getToDate());
        allocation.setActive(jpaEntity.getIsActive());
        return allocation;
    }

    public static AllocationJpaEntity toJpaEntity(Allocation domainModel) {
        AllocationJpaEntity jpaEntity = new AllocationJpaEntity();
        jpaEntity.setId(domainModel.getAllocationId());
        jpaEntity.setEmployeeId(domainModel.getEmployeeId());
        jpaEntity.setProjectId(domainModel.getProjectId());
        jpaEntity.setUtilisationPercentage(domainModel.getUtilisationPercentage());
        jpaEntity.setFromDate(domainModel.getFromDate());
        jpaEntity.setToDate(domainModel.getToDate());
        jpaEntity.setIsActive(domainModel.isActive());
        return jpaEntity;
    }
}
