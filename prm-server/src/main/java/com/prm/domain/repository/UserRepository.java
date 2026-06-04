package com.prm.domain.repository;

import com.prm.domain.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Port interface for User storage operations.
 * The domain layer depends on this interface; the infrastructure
 * layer provides the concrete implementation (JPA, NoSQL, etc.).
 */
public interface UserRepository {

    /**
     * Persist a new user or update an existing one.
     * @return the saved user with a generated ID (if new).
     */
    User save(User user);

    /**
     * Find a user by their unique internal ID.
     */
    Optional<User> findById(Integer userId);

    /**
     * Find a user by their unique username (used for login).
     */
    Optional<User> findByUsername(String username);

    /**
     * Find a user by their unique email address.
     */
    Optional<User> findByEmail(String email);

    /**
     * Retrieve all user accounts in the system.
     */
    List<User> findAll();

    /**
     * Check whether a username is already taken.
     */
    boolean existsByUsername(String username);

    /**
     * Check whether an email address is already registered.
     */
    boolean existsByEmail(String email);
}
