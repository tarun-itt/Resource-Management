package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.SystemConfiguration;
import com.prm.domain.repository.SystemConfigurationRepository;
import com.prm.infrastructure.persistence.entity.SystemConfigJpaEntity;
import com.prm.infrastructure.persistence.jpa.SystemConfigSpringDataRepository;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JPA-backed implementation of the domain SystemConfigurationRepository port.
 * The system_config table is now a key-value store.
 * This adapter assembles/disassembles the typed SystemConfiguration domain object.
 */
@Component
public class SystemConfigRepositoryAdapter implements SystemConfigurationRepository {

    private static final String KEY_LLM_PROVIDER    = "llm_provider";
    private static final String KEY_LLM_API_KEY     = "llm_api_key";
    private static final String KEY_INTERVAL_HOURS  = "scheduler_interval_hours";
    private static final String KEY_MAX_HOURS       = "max_weekly_hours";

    private final SystemConfigSpringDataRepository springDataRepository;

    public SystemConfigRepositoryAdapter(SystemConfigSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public SystemConfiguration save(SystemConfiguration config) {
        upsert(KEY_LLM_PROVIDER,   config.getLlmProvider() != null ? config.getLlmProvider() : "Gemini");
        upsert(KEY_LLM_API_KEY,    config.getLlmApiKey()   != null ? config.getLlmApiKey() : "");
        upsert(KEY_INTERVAL_HOURS, String.valueOf(config.getSchedulerIntervalHours()));
        upsert(KEY_MAX_HOURS,      String.valueOf(config.getMaxWeeklyHours()));
        return findConfiguration().orElse(config);
    }

    @Override
    public Optional<SystemConfiguration> findConfiguration() {
        List<SystemConfigJpaEntity> rows = springDataRepository.findAll();
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        String provider  = getValue(rows, KEY_LLM_PROVIDER,   "Gemini");
        String apiKey    = getValue(rows, KEY_LLM_API_KEY,    "");
        int intervalHrs  = getIntValue(rows, KEY_INTERVAL_HOURS, 4);
        int maxHrs       = getIntValue(rows, KEY_MAX_HOURS,      40);
        return Optional.of(new SystemConfiguration(null, provider, apiKey, intervalHrs, maxHrs));
    }

    // ── Private Helpers ───────────────────────────────────────────────

    private void upsert(String key, String value) {
        SystemConfigJpaEntity row = springDataRepository.findById(key)
                .orElseGet(() -> { SystemConfigJpaEntity e = new SystemConfigJpaEntity(); e.setKey(key); return e; });
        row.setValue(value);
        row.setUpdatedAt(LocalDateTime.now());
        springDataRepository.save(row);
    }

    private String getValue(List<SystemConfigJpaEntity> rows, String key, String defaultValue) {
        return rows.stream().filter(r -> key.equals(r.getKey()))
                .findFirst().map(SystemConfigJpaEntity::getValue).orElse(defaultValue);
    }

    private int getIntValue(List<SystemConfigJpaEntity> rows, String key, int defaultValue) {
        try {
            return Integer.parseInt(getValue(rows, key, String.valueOf(defaultValue)));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
