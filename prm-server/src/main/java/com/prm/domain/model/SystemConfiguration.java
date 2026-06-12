package com.prm.domain.model;

/**
 * Domain model for system operational settings.
 * LLM provider configuration (keys, URLs, active provider) has moved to
 * {@link LlmProvider} / {@code llm_providers} table.
 */
public class SystemConfiguration {

    private Integer configId;
    private int schedulerIntervalHours;
    private int maxWeeklyHours;

    public SystemConfiguration() {
    }

    public SystemConfiguration(Integer configId, int schedulerIntervalHours, int maxWeeklyHours) {
        this.configId = configId;
        this.schedulerIntervalHours = schedulerIntervalHours;
        this.maxWeeklyHours = maxWeeklyHours;
    }

    public Integer getConfigId() { return configId; }
    public void setConfigId(Integer configId) { this.configId = configId; }

    public int getSchedulerIntervalHours() { return schedulerIntervalHours; }
    public void setSchedulerIntervalHours(int schedulerIntervalHours) { this.schedulerIntervalHours = schedulerIntervalHours; }

    public int getMaxWeeklyHours() { return maxWeeklyHours; }
    public void setMaxWeeklyHours(int maxWeeklyHours) { this.maxWeeklyHours = maxWeeklyHours; }
}
