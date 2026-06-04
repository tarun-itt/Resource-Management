package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.repository.SystemConfigurationRepository;
import com.prm.infrastructure.persistence.jpa.SystemConfigSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.SystemConfigMapper;

import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * JPA-backed implementation of the domain SystemConfigurationRepository port.
 * The system_config table always has exactly one row with id = 1.
 */
@Component
public class SystemConfigRepositoryAdapter implements SystemConfigurationRepository {

    private static final int SINGLETON_CONFIG_ID = 1;

    private final SystemConfigSpringDataRepository springDataRepository;

    public SystemConfigRepositoryAdapter(SystemConfigSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public SystemConfiguration save(SystemConfiguration configuration) {
        configuration.setConfigId(SINGLETON_CONFIG_ID);
        return SystemConfigMapper.toDomain(
                springDataRepository.save(SystemConfigMapper.toJpaEntity(configuration)));
    }

    @Override
    public Optional<SystemConfiguration> findConfiguration() {
        return springDataRepository.findById(SINGLETON_CONFIG_ID)
                .map(SystemConfigMapper::toDomain);
    }
}
