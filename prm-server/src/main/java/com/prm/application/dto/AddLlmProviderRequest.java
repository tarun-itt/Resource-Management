package com.prm.application.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to register a new LLM provider.
 */
public class AddLlmProviderRequest {

    @NotBlank(message = "Provider name is required")
    private String name;

    private String baseUrl;
    private String apiKey;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
}
