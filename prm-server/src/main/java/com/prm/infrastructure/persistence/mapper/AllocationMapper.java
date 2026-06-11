package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.Allocation;
import com.prm.infrastructure.persistence.entity.AllocationJpaEntity;

/**
 * Converts between the domain Allocation model and the AllocationJpaEntity.
 */
public final class AllocationMapper {

    private AllocationMapper() {
    }

    public static Allocation toDomain(AllocationJpaEntity jpa) {
        Allocation allocation = new Allocation();
        allocation.setAllocationId(jpa.getId());
        allocation.setUserId(jpa.getUserId());
        allocation.setProjectId(jpa.getProjectId());
        allocation.setUtilisationPercentage(jpa.getUtilisationPercentage());
        allocation.setFromDate(jpa.getFromDate());
        allocation.setToDate(jpa.getToDate());
        allocation.setActive(jpa.getIsActive());
        allocation.setCreatedBy(jpa.getCreatedBy());
        allocation.setCreatedAt(jpa.getCreatedAt());
        return allocation;
    }

    public static AllocationJpaEntity toJpaEntity(Allocation domain) {
        AllocationJpaEntity jpa = new AllocationJpaEntity();
        jpa.setId(domain.getAllocationId());
        jpa.setUserId(domain.getUserId());
        jpa.setProjectId(domain.getProjectId());
        jpa.setUtilisationPercentage(domain.getUtilisationPercentage());
        jpa.setFromDate(domain.getFromDate());
        jpa.setToDate(domain.getToDate());
        jpa.setIsActive(domain.isActive());
        jpa.setCreatedBy(domain.getCreatedBy());
        jpa.setCreatedAt(domain.getCreatedAt());
        return jpa;
    }
}
