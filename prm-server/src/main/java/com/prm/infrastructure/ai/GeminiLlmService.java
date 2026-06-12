package com.prm.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prm.application.service.LlmProviderService;
import com.prm.application.service.LlmService;
import com.prm.domain.exception.LlmException;
import com.prm.domain.model.LlmProvider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Gemini (Google Generative AI) implementation of {@link LlmService}.
 * Uses the {@code gemini-flash-latest} model.
 *
 * <p>This bean is NOT marked {@code @Primary}. It is selected at runtime by
 * {@link LlmServiceRouter} when {@code llm_provider} is set to "Gemini".
 *
 * <p>API key is read at call-time from {@link SystemConfigService} so it can
 * be updated via the Admin UI without restarting the server.
 */
@Component("geminiLlmService")
public class GeminiLlmService implements LlmService {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);

    private final LlmProviderService llmProviderService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String fallbackApiKey;
    private final String baseUrl;

    public GeminiLlmService(LlmProviderService llmProviderService,
                             @Value("${prm.llm.api-key:}") String fallbackApiKey,
                             @Value("${prm.llm.gemini.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent}") String baseUrl) {
        this.llmProviderService = llmProviderService;
        this.fallbackApiKey = fallbackApiKey;
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String generateContent(String prompt) {
        LlmProvider provider = llmProviderService.getProviderByName("Gemini");
        String dbKey = provider.getApiKey();
        String dbUrl = provider.getBaseUrl();
        // DB values take priority; fall back to application.properties
        String apiKey = (dbKey != null && !dbKey.isBlank()) ? dbKey : fallbackApiKey;
        String resolvedUrl = (dbUrl != null && !dbUrl.isBlank()) ? dbUrl : baseUrl;

        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException(
                    "LLM API key is not configured. Please set it via Admin → System Configuration.");
        }

        String requestBody = buildRequestBody(prompt);

        // Pass key via X-goog-api-key header — avoids key appearing in server/access logs
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(resolvedUrl))
                .header("Content-Type", "application/json")
                .header("X-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .timeout(REQUEST_TIMEOUT)
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 400) {
                throw new LlmException("Gemini API rejected the request (400). Check your API key.");
            }
            if (response.statusCode() == 429) {
                throw new LlmException("Gemini API rate limit exceeded (429). Please try again later.");
            }
            if (response.statusCode() != 200) {
                throw new LlmException(
                        "Gemini API returned HTTP " + response.statusCode() + ": " + response.body());
            }

            return extractResponseText(response.body());

        } catch (LlmException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("LLM request was interrupted.", e);
        } catch (Exception e) {
            throw new LlmException("Failed to call Gemini API: " + e.getMessage(), e);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────

    private String buildRequestBody(String prompt) {
        // Escape special characters for JSON
        String escaped = prompt
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");

        return "{\"contents\":[{\"parts\":[{\"text\":\"" + escaped + "\"}]}]}";
    }

    private String extractResponseText(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            return root
                    .path("candidates").get(0)
                    .path("content")
                    .path("parts").get(0)
                    .path("text")
                    .asText();
        } catch (Exception e) {
            throw new LlmException("Could not parse Gemini API response: " + e.getMessage(), e);
        }
    }
}
