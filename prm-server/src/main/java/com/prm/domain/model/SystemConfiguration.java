package com.prm.domain.model;

/**
 * Domain model representing the single-row system configuration.
 * Stores global settings like LLM provider, API key, scheduler
 * interval, and maximum weekly working hours.
 */
public class SystemConfiguration {

    private Integer configId;
    private String llmProvider;
    private String llmApiKey;
    private int schedulerIntervalHours;
    private int maxWeeklyHours;

    public SystemConfiguration() {
    }

    public SystemConfiguration(Integer configId, String llmProvider, String llmApiKey,
                               int schedulerIntervalHours, int maxWeeklyHours) {
        this.configId = configId;
        this.llmProvider = llmProvider;
        this.llmApiKey = llmApiKey;
        this.schedulerIntervalHours = schedulerIntervalHours;
        this.maxWeeklyHours = maxWeeklyHours;
    }

    public Integer getConfigId() {
        return configId;
    }

    public void setConfigId(Integer configId) {
        this.configId = configId;
    }

    public String getLlmProvider() {
        return llmProvider;
    }

    public void setLlmProvider(String llmProvider) {
        this.llmProvider = llmProvider;
    }

    public String getLlmApiKey() {
        return llmApiKey;
    }

    public void setLlmApiKey(String llmApiKey) {
        this.llmApiKey = llmApiKey;
    }

    public int getSchedulerIntervalHours() {
        return schedulerIntervalHours;
    }

    public void setSchedulerIntervalHours(int schedulerIntervalHours) {
        this.schedulerIntervalHours = schedulerIntervalHours;
    }

    public int getMaxWeeklyHours() {
        return maxWeeklyHours;
    }

    public void setMaxWeeklyHours(int maxWeeklyHours) {
        this.maxWeeklyHours = maxWeeklyHours;
    }
}
