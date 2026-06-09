package com.prm.application.service;

/**
 * Port interface for LLM text generation.
 * Implementations are swappable — Gemini, Groq, OpenAI, etc.
 * Wire a different {@code LlmService} bean to switch providers
 * without touching any other application code.
 */
public interface LlmService {

    /**
     * Send a plain-text prompt to the configured LLM and return the
     * generated response text.
     *
     * @param prompt the fully-formed prompt to send
     * @return the model's text response
     * @throws LlmException if the provider returns an error or the API key
     *                      is not configured
     */
    String generateContent(String prompt);
}
