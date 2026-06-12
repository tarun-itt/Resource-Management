package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.UpdateSystemConfigRequest;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.model.SystemConfiguration;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin REST endpoints for system configuration.
 *
 * GET  /api/admin/system-config → View current settings
 * PUT  /api/admin/system-config → Update settings
 */
@Tag(name = "Admin – System Config", description = "Manage system configuration (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/system-config")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemConfigController {

    private final SystemConfigService systemConfigService;

    public AdminSystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    @Operation(summary = "Get system configuration", description = "Screen 3.4.4 — View current system settings (LLM, scheduler, max hours).")
    @GetMapping
    public ResponseEntity<ApiResponse<SystemConfiguration>> getConfiguration() {
        return ResponseEntity.ok(ApiResponse.success(systemConfigService.getConfiguration()));
    }

    @Operation(summary = "Update system configuration", description = "Screen 3.4.4 — Update system settings (LLM provider, scheduler interval, max billable hours).")
    @PutMapping
    public ResponseEntity<ApiResponse<SystemConfiguration>> updateConfiguration(
            @Valid @RequestBody UpdateSystemConfigRequest request) {

        SystemConfiguration updated = systemConfigService.updateConfiguration(request);
        return ResponseEntity.ok(ApiResponse.success("System configuration updated", updated));
    }
}
