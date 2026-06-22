package com.prm.application.service;

import com.prm.application.dto.AddLlmProviderRequest;
import com.prm.application.dto.LlmProviderResponse;
import com.prm.application.dto.UpdateLlmProviderRequest;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.LlmProvider;
import com.prm.domain.repository.LlmProviderRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Application service for managing LLM provider configurations.
 *
 * <p>Handles CRUD for the {@code llm_providers} table and controls which
 * provider is active. Each provider stores its own base URL and API key so
 * switching providers never overwrites another provider's credentials.
 */
@Service
public class LlmProviderService {

    private final LlmProviderRepository llmProviderRepository;

    public LlmProviderService(LlmProviderRepository llmProviderRepository) {
        this.llmProviderRepository = llmProviderRepository;
    }

    /** Returns all configured providers (keys hidden in response). */
    public List<LlmProviderResponse> getAllProviders() {
        return llmProviderRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    /**
     * Returns the currently active LlmProvider domain object.
     * Used internally by LLM service implementations to get the correct key/url.
     */
    public LlmProvider getActiveProvider() {
        return llmProviderRepository.findActive()
                .orElseThrow(() -> new ResourceNotFoundException("LlmProvider", "active"));
    }

    /**
     * Returns a provider by name (case-insensitive).
     * Each LLM service calls this with its own hard-coded name to get its credentials,
     * even when it is not the active provider (it may be used as a fallback).
     */
    public LlmProvider getProviderByName(String name) {
        return llmProviderRepository.findByName(name)
                .orElseThrow(() -> new ResourceNotFoundException("LlmProvider", name));
    }

    /** Updates base URL and/or API key for an existing provider. */
    public LlmProviderResponse updateProvider(Integer id, UpdateLlmProviderRequest request) {
        LlmProvider provider = llmProviderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("LlmProvider", id.toString()));

        if (request.getBaseUrl() != null) {
            provider.setBaseUrl(request.getBaseUrl().isBlank() ? null : request.getBaseUrl().strip());
        }
        if (request.getApiKey() != null && !request.getApiKey().isBlank()) {
            provider.setApiKey(request.getApiKey().strip());
        }

        return toResponse(llmProviderRepository.save(provider));
    }

    /** Sets the given provider as active; all others are deactivated. */
    public LlmProviderResponse activateProvider(Integer id) {
        LlmProvider activated = llmProviderRepository.activate(id);
        return toResponse(activated);
    }

    /** Adds a new provider entry. */
    public LlmProviderResponse addProvider(AddLlmProviderRequest request) {
        LlmProvider provider = new LlmProvider();
        provider.setName(request.getName().strip());
        provider.setBaseUrl(request.getBaseUrl() != null && !request.getBaseUrl().isBlank()
                ? request.getBaseUrl().strip() : null);
        provider.setApiKey(request.getApiKey() != null && !request.getApiKey().isBlank()
                ? request.getApiKey().strip() : null);
        provider.setActive(false);
        return toResponse(llmProviderRepository.save(provider));
    }

    // ── Private ────────────────────────────────────────────────────

    private LlmProviderResponse toResponse(LlmProvider p) {
        return new LlmProviderResponse(
                p.getId(),
                p.getName(),
                p.getBaseUrl(),
                p.getApiKey() != null && !p.getApiKey().isBlank(),
                p.isActive()
        );
    }
}
