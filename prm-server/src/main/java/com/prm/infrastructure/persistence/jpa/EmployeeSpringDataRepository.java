package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.ResourceProfileJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the resource_profiles table.
 * Still named EmployeeSpringDataRepository to minimise rename churn in adapters.
 */
@Repository
public interface EmployeeSpringDataRepository extends JpaRepository<ResourceProfileJpaEntity, Integer> {

    List<ResourceProfileJpaEntity> findByAvailabilityStatus(String status);

    List<ResourceProfileJpaEntity> findByManagerId(Integer managerId);
}
