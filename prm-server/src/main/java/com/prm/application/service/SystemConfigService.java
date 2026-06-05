package com.prm.application.service;

import com.prm.application.dto.UpdateSystemConfigRequest;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.repository.SystemConfigurationRepository;

import org.springframework.stereotype.Service;

/**
 * Manages the single-row system configuration table.
 * Maps to Screen 3.4.4 — System Settings (Admin only).
 */
@Service
public class SystemConfigService {

    private final SystemConfigurationRepository configRepository;

    public SystemConfigService(SystemConfigurationRepository configRepository) {
        this.configRepository = configRepository;
    }

    /**
     * Retrieve the current system configuration.
     */
    public SystemConfiguration getConfiguration() {
        return configRepository.findConfiguration()
                .orElseThrow(() -> new ResourceNotFoundException("SystemConfiguration", "singleton"));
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
