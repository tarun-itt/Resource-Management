package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.RoleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for the roles table.
 */
@Repository("roleSpringDataRepository")
public interface RoleSpringDataRepository extends JpaRepository<RoleJpaEntity, Integer> {

    Optional<RoleJpaEntity> findByName(String name);
}
