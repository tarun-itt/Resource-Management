package com.prm.application.dto;

/**
 * Request to update an existing LLM provider's base URL and/or API key.
 * Both fields are optional — omitting one leaves it unchanged.
 */
public class UpdateLlmProviderRequest {

    /** New base URL. Pass blank string to clear. */
    private String baseUrl;

    /** New API key. Blank or null means no change. */
    private String apiKey;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
}
