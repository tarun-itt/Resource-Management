package com.prm.application.controller;

import com.prm.application.dto.AiSkillMatchRequest;
import com.prm.application.dto.AiTextResponse;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.TeamBuildRequest;
import com.prm.application.service.AiService;
import com.prm.application.service.LlmProviderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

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
 * POST /api/manager/ai/skill-match              → Skill Match (natural language query)
 * GET  /api/manager/ai/risk-summary/{projectId} → Risk Summary (project health paragraph)
 * POST /api/manager/ai/team-builder             → Team Builder (multi-role single-pass staffing)
 */
@Tag(name = "Manager – AI", description = "AI-assisted skill matching, risk summaries, and team building (Manager only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/manager/ai")
@PreAuthorize("hasRole('MANAGER')")
public class AiController {

    private final AiService aiService;
    private final LlmProviderService llmProviderService;

    public AiController(AiService aiService, LlmProviderService llmProviderService) {
        this.aiService = aiService;
        this.llmProviderService = llmProviderService;
    }

    @Operation(summary = "AI Skill Match", description = "Screen 4.5 / 4.2 — Accepts a natural language requirement and returns ranked resource suggestions from the manager's team roster.")
    @PostMapping("/skill-match")
    public ResponseEntity<ApiResponse<AiTextResponse>> skillMatch(
            @Valid @RequestBody AiSkillMatchRequest request,
            Authentication authentication) {
        Integer managerUserId = (Integer) authentication.getCredentials();
        String result = aiService.skillMatch(managerUserId, request.getQuery(), request.getProjectId());
        String provider = llmProviderService.getActiveProvider().getName();
        return ResponseEntity.ok(ApiResponse.success(new AiTextResponse(result, provider)));
    }

    @Operation(summary = "AI Risk Summary", description = "Screen 4.5 / 4.3 — Returns a plain-English health paragraph for the specified project, built from milestone, allocation, and risk-flag data.")
    @GetMapping("/risk-summary/{projectId}")
    public ResponseEntity<ApiResponse<AiTextResponse>> riskSummary(
            @PathVariable Integer projectId,
            Authentication authentication) {
        Integer managerUserId = (Integer) authentication.getCredentials();
        String result = aiService.riskSummary(managerUserId, projectId);
        String provider = llmProviderService.getActiveProvider().getName();
        return ResponseEntity.ok(ApiResponse.success(new AiTextResponse(result, provider)));
    }

    @Operation(summary = "AI Team Builder", description = "Screen 4.5 — Single-pass best-match staffing across the company-wide resource pool. Unfilled roles include a plain-English gap explanation.")
    @PostMapping("/team-builder")
    public ResponseEntity<ApiResponse<AiTextResponse>> teamBuilder(
            @Valid @RequestBody TeamBuildRequest request,
            Authentication authentication) {
        Integer managerUserId = (Integer) authentication.getCredentials();
        String result = aiService.buildTeam(managerUserId, request);
        String provider = llmProviderService.getActiveProvider().getName();
        return ResponseEntity.ok(ApiResponse.success(new AiTextResponse(result, provider)));
    }
}
