package com.prm.application.dto;

/**
 * Read-only response for a single LLM provider.
 * {@code apiKeyConfigured} is a boolean so the actual key is never sent over the wire.
 */
public class LlmProviderResponse {

    private Integer id;
    private String name;
    private String baseUrl;
    private boolean apiKeyConfigured;
    private boolean active;

    public LlmProviderResponse() {
    }

    public LlmProviderResponse(Integer id, String name, String baseUrl,
                                boolean apiKeyConfigured, boolean active) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.apiKeyConfigured = apiKeyConfigured;
        this.active = active;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public boolean isApiKeyConfigured() { return apiKeyConfigured; }
    public void setApiKeyConfigured(boolean apiKeyConfigured) { this.apiKeyConfigured = apiKeyConfigured; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
