package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.User;
import com.prm.domain.repository.UserRepository;
import com.prm.infrastructure.persistence.entity.UserJpaEntity;
import com.prm.infrastructure.persistence.jpa.UserSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.UserMapper;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain UserRepository port.
 * This adapter translates between domain models and JPA entities,
 * delegating actual persistence to Spring Data.
 */
@Component
public class UserRepositoryAdapter implements UserRepository {

    private final UserSpringDataRepository springDataRepository;

    public UserRepositoryAdapter(UserSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public User save(User user) {
        UserJpaEntity jpaEntity = UserMapper.toJpaEntity(user);
        UserJpaEntity savedEntity = springDataRepository.save(jpaEntity);
        return UserMapper.toDomain(savedEntity);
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
