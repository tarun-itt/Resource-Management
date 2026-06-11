package com.prm.application.controller;

import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.UpdateSystemConfigRequest;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.model.SystemConfiguration;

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
@RestController
@RequestMapping("/api/admin/system-config")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSystemConfigController {

    private final SystemConfigService systemConfigService;

    public AdminSystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    /**
     * Screen 3.4.4 — View system configuration.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<SystemConfiguration>> getConfiguration() {
        return ResponseEntity.ok(ApiResponse.success(systemConfigService.getConfiguration()));
    }

    /**
     * Screen 3.4.4 — Update system configuration (LLM, scheduler, max hours).
     */
    @PutMapping
    public ResponseEntity<ApiResponse<SystemConfiguration>> updateConfiguration(
            @Valid @RequestBody UpdateSystemConfigRequest request) {

        SystemConfiguration updated = systemConfigService.updateConfiguration(request);
        return ResponseEntity.ok(ApiResponse.success("System configuration updated", updated));
    }
}
