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
 * Groq implementation of {@link LlmService}.
 * Uses the OpenAI-compatible Groq Chat Completions API with the
 * {@code llama-3.3-70b-versatile} model.
 *
 * <p>API key is read at call-time from {@link SystemConfigService} so it
 * can be updated via Admin → System Configuration without a server restart.
 *
 * <p>This bean is NOT marked {@code @Primary}. It is selected at runtime by
 * {@link LlmServiceRouter} when {@code llm_provider} is set to "Groq".
 */
@Component("groqLlmService")
public class GroqLlmService implements LlmService {

    private static final String MODEL = "llama-3.3-70b-versatile";

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);

    private final LlmProviderService llmProviderService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String fallbackApiKey;
    private final String baseUrl;

    public GroqLlmService(LlmProviderService llmProviderService,
                          @Value("${prm.llm.api-key:}") String fallbackApiKey,
                          @Value("${prm.llm.groq.url:https://api.groq.com/openai/v1/chat/completions}") String baseUrl) {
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
        LlmProvider provider = llmProviderService.getProviderByName("Groq");
        String dbKey = provider.getApiKey();
        String dbUrl = provider.getBaseUrl();
        String apiKey = (dbKey != null && !dbKey.isBlank()) ? dbKey : fallbackApiKey;
        String resolvedUrl = (dbUrl != null && !dbUrl.isBlank()) ? dbUrl : baseUrl;

        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException(
                    "LLM API key is not configured. Please set it via Admin → System Configuration.");
        }

        String requestBody = buildRequestBody(prompt);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(resolvedUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .timeout(REQUEST_TIMEOUT)
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 401) {
                throw new LlmException("Groq API rejected the request (401). Check your API key.");
            }
            if (response.statusCode() == 429) {
                throw new LlmException("Groq API rate limit exceeded (429). Please try again later.");
            }
            if (response.statusCode() != 200) {
                throw new LlmException(
                        "Groq API returned HTTP " + response.statusCode() + ": " + response.body());
            }

            return extractResponseText(response.body());

        } catch (LlmException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("LLM request was interrupted.", e);
        } catch (Exception e) {
            throw new LlmException("Failed to call Groq API: " + e.getMessage(), e);
        }
    }

    // ── Helpers ────────────────────────────────────────────────────

    private String buildRequestBody(String prompt) {
        String escaped = prompt
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");

        return "{"
                + "\"model\":\"" + MODEL + "\","
                + "\"messages\":[{\"role\":\"user\",\"content\":\"" + escaped + "\"}]"
                + "}";
    }

    private String extractResponseText(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            return root
                    .path("choices").get(0)
                    .path("message")
                    .path("content")
                    .asText();
        } catch (Exception e) {
            throw new LlmException("Could not parse Groq API response: " + e.getMessage(), e);
        }
    }
}
