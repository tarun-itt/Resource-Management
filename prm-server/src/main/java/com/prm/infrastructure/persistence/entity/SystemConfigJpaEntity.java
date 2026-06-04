package com.prm.infrastructure.persistence.entity;

import jakarta.persistence.*;

/**
 * JPA entity mapped to the "system_config" database table.
 * This is a single-row configuration table.
 */
@Entity
@Table(name = "system_config")
public class SystemConfigJpaEntity {

    @Id
    private Integer id = 1;

    @Column(name = "llm_provider", length = 50)
    private String llmProvider = "Gemini";

    @Column(name = "llm_api_key", length = 255)
    private String llmApiKey;

    @Column(name = "scheduler_interval_hours")
    private Integer schedulerIntervalHours = 4;

    @Column(name = "max_weekly_hours")
    private Integer maxWeeklyHours = 40;

    // ── Getters and Setters ─────────────────────────────────────

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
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

    public Integer getSchedulerIntervalHours() {
        return schedulerIntervalHours;
    }

    public void setSchedulerIntervalHours(Integer schedulerIntervalHours) {
        this.schedulerIntervalHours = schedulerIntervalHours;
    }

    public Integer getMaxWeeklyHours() {
        return maxWeeklyHours;
    }

    public void setMaxWeeklyHours(Integer maxWeeklyHours) {
        this.maxWeeklyHours = maxWeeklyHours;
    }
}
