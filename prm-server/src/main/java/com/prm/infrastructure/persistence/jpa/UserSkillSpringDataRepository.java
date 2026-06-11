package com.prm.infrastructure.persistence.jpa;

import com.prm.infrastructure.persistence.entity.UserSkillJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA repository for the user_skills table.
 * Replaces the old EmployeeSkillSpringDataRepository.
 */
@Repository
public interface UserSkillSpringDataRepository
        extends JpaRepository<UserSkillJpaEntity, UserSkillJpaEntity.UserSkillId> {

    List<UserSkillJpaEntity> findByUserIdAndIsActiveTrue(Integer userId);

    @Modifying
    @Query("UPDATE UserSkillJpaEntity u SET u.isActive = false "
         + "WHERE u.userId = :userId AND u.skillId = :skillId")
    void softDeleteByUserIdAndSkillId(
            @Param("userId") Integer userId,
            @Param("skillId") Integer skillId);

    boolean existsByUserIdAndSkillIdAndIsActiveTrue(Integer userId, Integer skillId);
}
