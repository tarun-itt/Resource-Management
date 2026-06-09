package com.prm.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prm.application.service.LlmService;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.exception.LlmException;
import com.prm.domain.model.SystemConfiguration;

import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Gemini (Google Generative AI) implementation of {@link LlmService}.
 * Uses the free-tier {@code gemini-1.5-flash} model.
 *
 * To swap to a different provider (e.g. Groq, OpenAI):
 *   1. Implement {@link LlmService} in a new class.
 *   2. Annotate it with {@code @Primary} or use a Spring {@code @Profile}.
 *   3. This class requires no modifications.
 *
 * API key is read at call-time from {@link SystemConfigService} so it can
 * be updated via the Admin UI without restarting the server.
 */
@Service
public class GeminiLlmService implements LlmService {

    private static final String GEMINI_API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private final SystemConfigService systemConfigService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public GeminiLlmService(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String generateContent(String prompt) {
        SystemConfiguration config = systemConfigService.getConfiguration();
        String apiKey = config.getLlmApiKey();

        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException(
                    "LLM API key is not configured. Please set it via Admin → System Configuration.");
        }

        String requestBody = buildRequestBody(prompt);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(GEMINI_API_URL + apiKey))
                .header("Content-Type", "application/json")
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
