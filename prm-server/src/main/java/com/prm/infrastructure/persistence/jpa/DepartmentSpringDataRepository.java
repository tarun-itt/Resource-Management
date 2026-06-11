package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.DepartmentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for the departments table.
 */
@Repository
public interface DepartmentSpringDataRepository extends JpaRepository<DepartmentJpaEntity, Integer> {

    Optional<DepartmentJpaEntity> findByNameIgnoreCase(String name);
}
