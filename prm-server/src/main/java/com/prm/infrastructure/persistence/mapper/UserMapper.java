package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.User;
import com.prm.domain.model.enums.UserRole;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;
import com.prm.infrastructure.persistence.entity.UserRoleJpaEntity;

/**
 * Converts between the domain User model and the UserJpaEntity.
 */
public final class UserMapper {

    private UserMapper() {
    }

    public static User toDomain(UserJpaEntity jpa) {
        User user = new User();
        user.setUserId(jpa.getId());
        user.setUsername(jpa.getUsername());
        user.setEmail(jpa.getEmail());
        user.setPasswordHash(jpa.getPasswordHash());
        user.setFullName(jpa.getFullName());
        user.setDepartmentId(jpa.getDepartmentId());
        user.setDesignation(jpa.getDesignation());
        user.setActive(Boolean.TRUE.equals(jpa.getIsActive()));
        user.setPasswordExpiresAt(jpa.getPasswordExpiresAt());
        user.setCreatedAt(jpa.getCreatedAt());
        // Derive role from user_roles (eagerly loaded); default to EMPLOYEE if none found
        UserRole role = jpa.getUserRoles().stream()
                .filter(ur -> ur.getRole() != null)
                .findFirst()
                .map(ur -> {
                    try { return UserRole.valueOf(ur.getRole().getName()); }
                    catch (IllegalArgumentException e) { return UserRole.EMPLOYEE; }
                })
                .orElse(UserRole.EMPLOYEE);
        user.setRole(role);
        return user;
    }

    public static UserJpaEntity toJpaEntity(User domain) {
        UserJpaEntity jpa = new UserJpaEntity();
        jpa.setId(domain.getUserId());
        jpa.setUsername(domain.getUsername());
        jpa.setEmail(domain.getEmail());
        jpa.setPasswordHash(domain.getPasswordHash());
        jpa.setFullName(domain.getFullName());
        jpa.setDepartmentId(domain.getDepartmentId());
        jpa.setDesignation(domain.getDesignation());
        jpa.setIsActive(domain.isActive());
        jpa.setPasswordExpiresAt(domain.getPasswordExpiresAt());
        jpa.setCreatedAt(domain.getCreatedAt());
        return jpa;
    }
}
