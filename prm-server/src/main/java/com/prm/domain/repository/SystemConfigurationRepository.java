package com.prm.domain.repository;

import com.prm.domain.model.SystemConfiguration;

import java.util.Optional;

/**
 * Port interface for SystemConfiguration storage operations.
 * The system_config table is a single-row table.
 */
public interface SystemConfigurationRepository {

    SystemConfiguration save(SystemConfiguration configuration);

    /**
     * Retrieve the single system configuration row.
     */
    Optional<SystemConfiguration> findConfiguration();
}
