package com.prm.domain.repository;

import com.prm.domain.model.LlmProvider;

import java.util.List;
import java.util.Optional;

/**
 * Domain port for LLM provider persistence.
 */
public interface LlmProviderRepository {

    List<LlmProvider> findAll();

    Optional<LlmProvider> findActive();

    Optional<LlmProvider> findById(Integer id);

    Optional<LlmProvider> findByName(String name);

    LlmProvider save(LlmProvider provider);

    /**
     * Sets the given provider as active and deactivates all others.
     * Returns the newly activated provider.
     */
    LlmProvider activate(Integer id);
}
