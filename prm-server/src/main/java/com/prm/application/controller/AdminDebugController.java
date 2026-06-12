package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.infrastructure.config.ResourceStatusScheduler;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * TEMPORARY — Admin debug endpoints for manually triggering scheduler jobs.
 *
 * This controller is ONLY active when the Spring profile "dev" or "test" is set.
 * Remove or disable this file before deploying to production.
 *
 * POST /api/admin/debug/trigger-reminder1        → Run Monday reminder job
 * POST /api/admin/debug/trigger-reminder2-freeze → Run Tuesday freeze job
 * POST /api/admin/debug/trigger-health-check     → Run project health + at-risk emails
 */
@Tag(name = "Admin – Debug (DEV ONLY)", description = "Manually trigger scheduler jobs for testing email notifications")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/debug")
@PreAuthorize("hasRole('ADMIN')")
@Profile({"dev", "test"})
public class AdminDebugController {

    private final ResourceStatusScheduler scheduler;

    public AdminDebugController(ResourceStatusScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Operation(summary = "Trigger Reminder 1 job",
            description = "Manually runs the Monday 09:00 job: flags missed timesheets for last week and sends Reminder 1 emails.")
    @PostMapping("/trigger-reminder1")
    public ResponseEntity<ApiResponse<String>> triggerReminder1() {
        scheduler.flagMissedTimesheetsAndSendReminder1();
        return ResponseEntity.ok(ApiResponse.success("Reminder 1 job completed. Check logs for email details."));
    }

    @Operation(summary = "Trigger Reminder 2 + Freeze job",
            description = "Manually runs the Tuesday 09:00 job: sends Reminder 2 and freezes access for resources with reminder_count=1.")
    @PostMapping("/trigger-reminder2-freeze")
    public ResponseEntity<ApiResponse<String>> triggerReminder2AndFreeze() {
        scheduler.sendSecondReminderAndFreezeAccess();
        return ResponseEntity.ok(ApiResponse.success("Reminder 2 + freeze job completed. Check logs for email details."));
    }

    @Operation(summary = "Trigger project health + at-risk notification job",
            description = "Manually runs the project health evaluation: re-evaluates all active projects and sends AT_RISK emails where due.")
    @PostMapping("/trigger-health-check")
    public ResponseEntity<ApiResponse<String>> triggerHealthCheck() {
        scheduler.recomputeEmployeeStatuses();
        return ResponseEntity.ok(ApiResponse.success("Health check job completed. Check logs for email details."));
    }
}
