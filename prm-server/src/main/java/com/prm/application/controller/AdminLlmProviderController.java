package com.prm.application.controller;

import com.prm.application.dto.AddLlmProviderRequest;
import com.prm.application.dto.ApiResponse;
import com.prm.application.dto.LlmProviderResponse;
import com.prm.application.dto.UpdateLlmProviderRequest;
import com.prm.application.service.LlmProviderService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin REST endpoints for LLM provider management.
 *
 * GET    /api/admin/llm-providers              → list all providers
 * POST   /api/admin/llm-providers              → add a new provider
 * PUT    /api/admin/llm-providers/{id}         → update key / base URL
 * POST   /api/admin/llm-providers/{id}/activate → make provider active
 */
@Tag(name = "Admin – LLM Providers", description = "Manage LLM provider configurations (Admin only)")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/admin/llm-providers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminLlmProviderController {

    private final LlmProviderService llmProviderService;

    public AdminLlmProviderController(LlmProviderService llmProviderService) {
        this.llmProviderService = llmProviderService;
    }

    @Operation(summary = "List all LLM providers")
    @GetMapping
    public ResponseEntity<ApiResponse<List<LlmProviderResponse>>> listProviders() {
        return ResponseEntity.ok(ApiResponse.success(llmProviderService.getAllProviders()));
    }

    @Operation(summary = "Add a new LLM provider")
    @PostMapping
    public ResponseEntity<ApiResponse<LlmProviderResponse>> addProvider(
            @Valid @RequestBody AddLlmProviderRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Provider added", llmProviderService.addProvider(request)));
    }

    @Operation(summary = "Update an LLM provider's API key and/or base URL")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LlmProviderResponse>> updateProvider(
            @PathVariable Integer id,
            @RequestBody UpdateLlmProviderRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Provider updated", llmProviderService.updateProvider(id, request)));
    }

    @Operation(summary = "Set an LLM provider as the active provider")
    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<LlmProviderResponse>> activateProvider(@PathVariable Integer id) {
        return ResponseEntity.ok(ApiResponse.success("Provider activated", llmProviderService.activateProvider(id)));
    }
}
