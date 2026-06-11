package com.prm.application.controller;

import com.prm.application.dto.AiSkillMatchRequest;
import com.prm.application.dto.AiTextResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.service.AiService;
import com.prm.application.service.SystemConfigService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Manager REST endpoints for AI-assisted features (Screen 4.5).
 *
 * POST /api/manager/ai/skill-match             → Skill Match (natural language query)
 * GET  /api/manager/ai/risk-summary/{projectId} → Risk Summary (project health paragraph)
 */
@RestController
@RequestMapping("/api/manager/ai")
@PreAuthorize("hasRole('MANAGER')")
public class AiController {

    private final AiService aiService;
    private final SystemConfigService systemConfigService;

    public AiController(AiService aiService, SystemConfigService systemConfigService) {
        this.aiService = aiService;
        this.systemConfigService = systemConfigService;
    }

    /**
     * Screen 4.5 option 1 / Screen 4.2 option 1 — AI Skill Match.
     * Accepts a natural language requirement and returns ranked suggestions
     * from the manager's team roster.
     */
    @PostMapping("/skill-match")
    public ResponseEntity<ApiResponse<AiTextResponse>> skillMatch(
            @Valid @RequestBody AiSkillMatchRequest request,
            Authentication authentication) {
        Integer managerUserId = (Integer) authentication.getCredentials();
        String result = aiService.skillMatch(managerUserId, request.getQuery(), request.getProjectId());
        String provider = systemConfigService.getConfiguration().getLlmProvider();
        return ResponseEntity.ok(ApiResponse.success(new AiTextResponse(result, provider)));
    }

    /**
     * Screen 4.5 option 2 / Screen 4.3 [A] — AI Risk Summary.
     * Returns a plain-English health paragraph for the specified project,
     * built from milestone, allocation, and risk-flag data.
     */
    @GetMapping("/risk-summary/{projectId}")
    public ResponseEntity<ApiResponse<AiTextResponse>> riskSummary(
            @PathVariable Integer projectId,
            Authentication authentication) {
        Integer managerUserId = (Integer) authentication.getCredentials();
        String result = aiService.riskSummary(managerUserId, projectId);
        String provider = systemConfigService.getConfiguration().getLlmProvider();
        return ResponseEntity.ok(ApiResponse.success(new AiTextResponse(result, provider)));
    }
}
