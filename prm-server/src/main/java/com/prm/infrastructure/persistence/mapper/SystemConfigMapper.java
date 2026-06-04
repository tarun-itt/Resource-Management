package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.SystemConfiguration;
import com.prm.infrastructure.persistence.entity.SystemConfigJpaEntity;

/**
 * Converts between the domain SystemConfiguration model and its JPA entity.
 */
public final class SystemConfigMapper {

    private SystemConfigMapper() {
    }

    public static SystemConfiguration toDomain(SystemConfigJpaEntity jpaEntity) {
        SystemConfiguration config = new SystemConfiguration();
        config.setConfigId(jpaEntity.getId());
        config.setLlmProvider(jpaEntity.getLlmProvider());
        config.setLlmApiKey(jpaEntity.getLlmApiKey());
        config.setSchedulerIntervalHours(jpaEntity.getSchedulerIntervalHours());
        config.setMaxWeeklyHours(jpaEntity.getMaxWeeklyHours());
        return config;
    }

    public static SystemConfigJpaEntity toJpaEntity(SystemConfiguration domainModel) {
        SystemConfigJpaEntity jpaEntity = new SystemConfigJpaEntity();
        jpaEntity.setId(domainModel.getConfigId());
        jpaEntity.setLlmProvider(domainModel.getLlmProvider());
        jpaEntity.setLlmApiKey(domainModel.getLlmApiKey());
        jpaEntity.setSchedulerIntervalHours(domainModel.getSchedulerIntervalHours());
        jpaEntity.setMaxWeeklyHours(domainModel.getMaxWeeklyHours());
        return jpaEntity;
    }
}
