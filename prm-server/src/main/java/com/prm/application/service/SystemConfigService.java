package com.prm.application.service;

import com.prm.application.dto.UpdateSystemConfigRequest;
import com.prm.domain.exception.ResourceNotFoundException;
import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.repository.SystemConfigurationRepository;

import org.springframework.stereotype.Service;

/**
 * Manages operational system settings (scheduler interval, max weekly hours).
 * LLM provider configuration is managed by {@link LlmProviderService}.
 */
@Service
public class SystemConfigService {

    private final SystemConfigurationRepository configRepository;

    public SystemConfigService(SystemConfigurationRepository configRepository) {
        this.configRepository = configRepository;
    }

    public SystemConfiguration getConfiguration() {
        return configRepository.findConfiguration()
                .orElseThrow(() -> new ResourceNotFoundException("SystemConfiguration", "singleton"));
    }

    public SystemConfiguration updateConfiguration(UpdateSystemConfigRequest request) {
        SystemConfiguration config = configRepository.findConfiguration()
                .orElseThrow(() -> new ResourceNotFoundException("SystemConfiguration", "singleton"));

        config.setSchedulerIntervalHours(request.getSchedulerIntervalHours());
        config.setMaxWeeklyHours(request.getMaxWeeklyHours());

        return configRepository.save(config);
    }
}
