package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.UserRoleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the user_roles table.
 */
@Repository
public interface UserRoleSpringDataRepository extends JpaRepository<UserRoleJpaEntity, Integer> {

    List<UserRoleJpaEntity> findByUserId(Integer userId);
}
