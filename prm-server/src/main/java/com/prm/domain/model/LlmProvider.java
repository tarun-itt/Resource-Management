package com.prm.domain.model;

/**
 * Domain model for a configured LLM provider.
 *
 * <p>Each row in the {@code llm_providers} table is one provider.
 * Exactly one has {@code active = true} at any time — that is the provider
 * the system currently uses for AI features.
 *
 * <p>Designed for future extensibility: an admin can add entirely new provider
 * entries (name + base URL + key) via the Admin UI. When the corresponding
 * {@link com.prm.infrastructure.ai.LlmService} implementation is available,
 * the router will route to it automatically by matching the provider name.
 */
public class LlmProvider {

    private Integer id;
    private String name;
    private String baseUrl;
    private String apiKey;
    private boolean active;

    public LlmProvider() {
    }

    public LlmProvider(Integer id, String name, String baseUrl, String apiKey, boolean active) {
        this.id = id;
        this.name = name;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.active = active;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
