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
 * Gemma (self-hosted Ollama) implementation of {@link LlmService}.
 * Uses the Ollama {@code /api/generate} endpoint with {@code stream:false}.
 *
 * <p>Request format:
 * <pre>
 * POST {prm.llm.gemma.url}/api/generate
 * Header: apikey: &lt;key&gt;
 * Body:   {"model":"gemma3:12b-it-q8_0","prompt":"...","stream":false}
 * </pre>
 *
 * <p>Response field: {@code response} (plain string).
 *
 * <p>This bean is NOT marked {@code @Primary}. It is selected at runtime by
 * {@link LlmServiceRouter} when {@code llm_provider} is set to "Gemma".
 *
 * <p>Base URL is resolved at call-time: DB value ({@code gemma_url} key in
 * {@code system_config}) takes priority; falls back to {@code prm.llm.gemma.url}
 * in application.properties. This lets the Admin update the URL via the Admin UI
 * without a server restart.
 *
 * <p>API key is read at call-time from {@link SystemConfigService} so it can be
 * updated via Admin → System Configuration without a server restart.
 */
@Component("gemmaLlmService")
public class GemmaLlmService implements LlmService {

    private static final String MODEL = "gemma3:12b-it-q8_0";
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);

    private final LlmProviderService llmProviderService;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String fallbackBaseUrl;
    private final String fallbackApiKey;

    public GemmaLlmService(LlmProviderService llmProviderService,
                            @Value("${prm.llm.gemma.url:}") String fallbackBaseUrl,
                            @Value("${prm.llm.api-key:}") String fallbackApiKey) {
        this.llmProviderService = llmProviderService;
        this.fallbackBaseUrl = fallbackBaseUrl;
        this.fallbackApiKey = fallbackApiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public String generateContent(String prompt) {
        LlmProvider provider = llmProviderService.getProviderByName("Gemma");

        // DB URL takes priority — Admin can update at runtime; fall back to application.properties
        String dbUrl = provider.getBaseUrl();
        String baseUrl = (dbUrl != null && !dbUrl.isBlank()) ? dbUrl : fallbackBaseUrl;

        if (baseUrl == null || baseUrl.isBlank()) {
            throw new LlmException(
                    "Gemma base URL is not configured. Set it via Admin → LLM Providers or prm.llm.gemma.url in application.properties.");
        }

        String dbKey = provider.getApiKey();
        String apiKey = (dbKey != null && !dbKey.isBlank()) ? dbKey : fallbackApiKey;

        if (apiKey == null || apiKey.isBlank()) {
            throw new LlmException(
                    "LLM API key is not configured. Please set it via Admin → System Configuration.");
        }

        String endpoint = baseUrl.stripTrailing() + "/api/generate";
        String requestBody = buildRequestBody(prompt);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .header("Content-Type", "application/json")
                .header("apikey", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .timeout(REQUEST_TIMEOUT)
                .build();

        try {
            HttpResponse<String> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new LlmException(
                        "Gemma API rejected the request (" + response.statusCode() + "). Check your API key.");
            }
            if (response.statusCode() != 200) {
                throw new LlmException(
                        "Gemma API returned HTTP " + response.statusCode() + ": " + response.body());
            }

            return extractResponseText(response.body());

        } catch (LlmException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmException("LLM request was interrupted.", e);
        } catch (Exception e) {
            throw new LlmException("Failed to call Gemma API: " + e.getMessage(), e);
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

        return "{\"model\":\"" + MODEL + "\",\"prompt\":\"" + escaped + "\",\"stream\":false}";
    }

    private String extractResponseText(String responseBody) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode responseNode = root.path("response");
            if (responseNode.isMissingNode() || responseNode.isNull()) {
                throw new LlmException("Unexpected Gemma response format: 'response' field missing. Body: "
                        + responseBody);
            }
            return responseNode.asText();
        } catch (LlmException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmException("Failed to parse Gemma response: " + e.getMessage(), e);
        }
    }
}
