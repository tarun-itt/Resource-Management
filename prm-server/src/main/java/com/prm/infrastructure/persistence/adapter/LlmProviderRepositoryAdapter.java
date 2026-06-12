package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.LlmProvider;
import com.prm.domain.repository.LlmProviderRepository;
import com.prm.infrastructure.persistence.entity.LlmProviderJpaEntity;
import com.prm.infrastructure.persistence.jpa.LlmProviderSpringDataRepository;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain {@link LlmProviderRepository} port.
 */
@Component
public class LlmProviderRepositoryAdapter implements LlmProviderRepository {

    private final LlmProviderSpringDataRepository springDataRepository;

    public LlmProviderRepositoryAdapter(LlmProviderSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public List<LlmProvider> findAll() {
        return springDataRepository.findAll().stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Optional<LlmProvider> findActive() {
        return springDataRepository.findByActiveTrue().map(this::toDomain);
    }

    @Override
    public Optional<LlmProvider> findById(Integer id) {
        return springDataRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<LlmProvider> findByName(String name) {
        return springDataRepository.findByNameIgnoreCase(name).map(this::toDomain);
    }

    @Override
    public LlmProvider save(LlmProvider provider) {
        LlmProviderJpaEntity entity = provider.getId() != null
                ? springDataRepository.findById(provider.getId())
                        .orElseGet(LlmProviderJpaEntity::new)
                : new LlmProviderJpaEntity();

        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(LocalDateTime.now());
        }
        entity.setName(provider.getName());
        entity.setBaseUrl(provider.getBaseUrl());
        entity.setApiKey(provider.getApiKey());
        entity.setActive(provider.isActive());
        entity.setUpdatedAt(LocalDateTime.now());

        return toDomain(springDataRepository.save(entity));
    }

    @Override
    public LlmProvider activate(Integer id) {
        LlmProviderJpaEntity target = springDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("LlmProvider", id.toString()));
        springDataRepository.deactivateAll();
        target.setActive(true);
        target.setUpdatedAt(LocalDateTime.now());
        return toDomain(springDataRepository.save(target));
    }

    // ── Mapping ────────────────────────────────────────────────────

    private LlmProvider toDomain(LlmProviderJpaEntity e) {
        return new LlmProvider(e.getId(), e.getName(), e.getBaseUrl(), e.getApiKey(), e.isActive());
    }
}
