package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.SystemConfigJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the system_config key-value table.
 */
@Repository
public interface SystemConfigSpringDataRepository extends JpaRepository<SystemConfigJpaEntity, String> {
}
