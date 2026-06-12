package com.prm.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Request body for updating operational system configuration (scheduler and hours limits).
 * LLM provider configuration is managed via /api/admin/llm-providers.
 */
public class UpdateSystemConfigRequest {

    @NotNull(message = "Scheduler interval is required")
    @Min(value = 1, message = "Scheduler interval must be at least 1 hour")
    @Max(value = 24, message = "Scheduler interval cannot exceed 24 hours")
    private Integer schedulerIntervalHours;

    @NotNull(message = "Max weekly hours is required")
    @Min(value = 1, message = "Max weekly hours must be at least 1")
    @Max(value = 80, message = "Max weekly hours cannot exceed 80")
    private Integer maxWeeklyHours;

    public UpdateSystemConfigRequest() {
    }

    public Integer getSchedulerIntervalHours() { return schedulerIntervalHours; }
    public void setSchedulerIntervalHours(Integer schedulerIntervalHours) { this.schedulerIntervalHours = schedulerIntervalHours; }

    public Integer getMaxWeeklyHours() { return maxWeeklyHours; }
    public void setMaxWeeklyHours(Integer maxWeeklyHours) { this.maxWeeklyHours = maxWeeklyHours; }
}
