package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.User;
import com.prm.domain.repository.UserRepository;
import com.prm.infrastructure.persistence.entity.RoleJpaEntity;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;
import com.prm.infrastructure.persistence.entity.UserRoleJpaEntity;
import com.prm.infrastructure.persistence.jpa.RoleSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.UserRoleSpringDataRepository;
import com.prm.infrastructure.persistence.jpa.UserSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.UserMapper;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain UserRepository port.
 * On save, also manages the user_roles entry to keep role assignment consistent.
 */
@Component
public class UserRepositoryAdapter implements UserRepository {

    private final UserSpringDataRepository springDataRepository;
    private final UserRoleSpringDataRepository userRoleRepository;
    private final RoleSpringDataRepository roleRepository;

    public UserRepositoryAdapter(UserSpringDataRepository springDataRepository,
                                 UserRoleSpringDataRepository userRoleRepository,
                                 RoleSpringDataRepository roleRepository) {
        this.springDataRepository = springDataRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity jpaEntity = UserMapper.toJpaEntity(user);
        UserJpaEntity savedEntity = springDataRepository.save(jpaEntity);

        // Upsert role in user_roles when a role is specified
        if (user.getRole() != null) {
            List<UserRoleJpaEntity> existing = userRoleRepository.findByUserId(savedEntity.getId());
            boolean alreadyHasRole = existing.stream()
                    .anyMatch(ur -> ur.getRole() != null
                            && user.getRole().name().equals(ur.getRole().getName()));
            if (!alreadyHasRole) {
                roleRepository.findByName(user.getRole().name()).ifPresent(roleEntity -> {
                    UserRoleJpaEntity entry = new UserRoleJpaEntity();
                    entry.setUserId(savedEntity.getId());
                    entry.setRole(roleEntity);
                    entry.setGrantedAt(LocalDateTime.now());
                    userRoleRepository.save(entry);
                });
            }
        }
        // Return the domain object directly (role is already set on it).
        // Re-fetching via findById returns the stale Hibernate L1-cached entity
        // whose userRoles collection does not yet include the row just inserted.
        user.setUserId(savedEntity.getId());
        return user;
    }

    @Override
    public Optional<User> findById(Integer userId) {
        return springDataRepository.findById(userId)
                .map(UserMapper::toDomain);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return springDataRepository.findByUsername(username)
                .map(UserMapper::toDomain);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return springDataRepository.findByEmail(email)
                .map(UserMapper::toDomain);
    }

    @Override
    public List<User> findAll() {
        return springDataRepository.findAll().stream()
                .map(UserMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByUsername(String username) {
        return springDataRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(String email) {
        return springDataRepository.existsByEmail(email);
    }
}
