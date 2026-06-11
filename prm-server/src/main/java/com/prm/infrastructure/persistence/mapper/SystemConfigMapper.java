package com.prm.infrastructure.persistence.mapper;

import com.prm.domain.model.SystemConfiguration;
import com.prm.infrastructure.persistence.entity.SystemConfigJpaEntity;

/**
 * @deprecated Replaced by inline conversion in SystemConfigRepositoryAdapter (key-value schema).
 */
@Deprecated
public final class SystemConfigMapper {

    private SystemConfigMapper() {
    }

    /**
     * No-op stub — the new SystemConfigJpaEntity is a key-value row, not a single config object.
     * Use SystemConfigRepositoryAdapter.findConfiguration() instead.
     */
    public static SystemConfiguration toDomain(SystemConfigJpaEntity jpaEntity) {
        throw new UnsupportedOperationException("Use SystemConfigRepositoryAdapter");
    }

    public static SystemConfigJpaEntity toJpaEntity(SystemConfiguration domainModel) {
        throw new UnsupportedOperationException("Use SystemConfigRepositoryAdapter");
    }
}
