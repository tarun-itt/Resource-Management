package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.User;
import com.prm.domain.model.enums.UserRole;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;

/**
 * Converts between the domain User model and the UserJpaEntity.
 * All methods are static since this class holds no state.
 */
public final class UserMapper {

    private UserMapper() {
        // Utility class — prevent instantiation
    }

    public static User toDomain(UserJpaEntity jpaEntity) {
        User user = new User();
        user.setUserId(jpaEntity.getId());
        user.setUsername(jpaEntity.getUsername());
        user.setEmail(jpaEntity.getEmail());
        user.setPasswordHash(jpaEntity.getPasswordHash());
        user.setFullName(jpaEntity.getFullName());
        user.setRole(UserRole.valueOf(jpaEntity.getRole()));
        user.setActive(jpaEntity.getIsActive());
        user.setForcePasswordChange(jpaEntity.getForcePasswordChange());
        user.setCreatedAt(jpaEntity.getCreatedAt());
        return user;
    }

    public static UserJpaEntity toJpaEntity(User domainModel) {
        UserJpaEntity jpaEntity = new UserJpaEntity();
        jpaEntity.setId(domainModel.getUserId());
        jpaEntity.setUsername(domainModel.getUsername());
        jpaEntity.setEmail(domainModel.getEmail());
        jpaEntity.setPasswordHash(domainModel.getPasswordHash());
        jpaEntity.setFullName(domainModel.getFullName());
        jpaEntity.setRole(domainModel.getRole().name());
        jpaEntity.setIsActive(domainModel.isActive());
        jpaEntity.setForcePasswordChange(domainModel.isForcePasswordChange());
        jpaEntity.setCreatedAt(domainModel.getCreatedAt());
        return jpaEntity;
    }
}
