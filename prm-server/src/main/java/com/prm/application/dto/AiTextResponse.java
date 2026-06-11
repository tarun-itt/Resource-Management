package com.prm.application.dto;

/**
 * Generic AI text response wrapper.
 * Carries the generated text and the provider name for transparency.
 */
public class AiTextResponse {

    private String result;
    private String provider;

    public AiTextResponse(String result, String provider) {
        this.result = result;
        this.provider = provider;
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public String getResult() {
        return result;
    }

    public String getProvider() {
        return provider;
    }
}
