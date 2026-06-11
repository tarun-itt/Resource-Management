package com.prm.application.service;

import com.prm.application.dto.UpdateSystemConfigRequest;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.repository.SystemConfigurationRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Manages the single-row system configuration table.
 * Maps to Screen 3.4.4 — System Settings (Admin only).
 */
@Service
public class SystemConfigService {

    private final SystemConfigurationRepository configRepository;
    private final String fallbackApiKey;

    public SystemConfigService(SystemConfigurationRepository configRepository,
                               @Value("${prm.llm.api-key:}") String fallbackApiKey) {
        this.configRepository = configRepository;
        this.fallbackApiKey = fallbackApiKey;
    }

    /**
     * Retrieve the current system configuration.
     * If the DB key is null, the fallback from application.properties is returned
     * so the admin panel correctly reflects that a key is configured.
     */
    public SystemConfiguration getConfiguration() {
        SystemConfiguration config = configRepository.findConfiguration()
                .orElseThrow(() -> new ResourceNotFoundException("SystemConfiguration", "singleton"));
        if ((config.getLlmApiKey() == null || config.getLlmApiKey().isBlank())
                && fallbackApiKey != null && !fallbackApiKey.isBlank()) {
            config.setLlmApiKey(fallbackApiKey);
        }
        return config;
    }

    /**
     * Update system configuration settings (LLM provider, API key, scheduler, max hours).
     */
    public SystemConfiguration updateConfiguration(UpdateSystemConfigRequest request) {
        SystemConfiguration config = configRepository.findConfiguration()
                .orElseThrow(() -> new ResourceNotFoundException("SystemConfiguration", "singleton"));

        config.setLlmProvider(request.getLlmProvider());
        if (request.getLlmApiKey() != null && !request.getLlmApiKey().isBlank()) {
            config.setLlmApiKey(request.getLlmApiKey());
        }
        config.setSchedulerIntervalHours(request.getSchedulerIntervalHours());
        config.setMaxWeeklyHours(request.getMaxWeeklyHours());

        return configRepository.save(config);
    }
}
