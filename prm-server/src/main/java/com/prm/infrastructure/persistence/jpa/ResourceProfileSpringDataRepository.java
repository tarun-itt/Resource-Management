package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.ResourceProfileJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the resource_profiles table.
 */
@Repository
public interface ResourceProfileSpringDataRepository
        extends JpaRepository<ResourceProfileJpaEntity, Integer> {

    List<ResourceProfileJpaEntity> findByAvailabilityStatus(String availabilityStatus);

    List<ResourceProfileJpaEntity> findByManagerId(Integer managerId);

    List<ResourceProfileJpaEntity> findByManagerIdAndTimesheetFrozenTrue(Integer managerId);
}
