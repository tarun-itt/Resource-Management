package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.EmployeeJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for the employees table.
 */
@Repository
public interface EmployeeSpringDataRepository extends JpaRepository<EmployeeJpaEntity, Integer> {

    Optional<EmployeeJpaEntity> findByUserId(Integer userId);

    List<EmployeeJpaEntity> findByStatusAndIsActiveTrue(String status);

    List<EmployeeJpaEntity> findByDepartmentIgnoreCaseAndIsActiveTrue(String department);

    List<EmployeeJpaEntity> findByIsActiveTrue();

    boolean existsByUserId(Integer userId);

    List<EmployeeJpaEntity> findByManagerIdAndIsActiveTrue(Integer managerId);
}
