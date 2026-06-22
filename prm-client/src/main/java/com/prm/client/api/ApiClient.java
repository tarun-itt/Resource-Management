package com.prm.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * HTTP client that communicates with the PRM REST API server.
 * Handles authentication token management, JSON serialisation,
 * and provides typed request methods (GET, POST, PUT).
 *
 * This class uses java.net.http.HttpClient (Java 11+), so
 * no external HTTP libraries are needed.
 */
public class ApiClient {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(120);
    private static final String CONTENT_TYPE_JSON = "application/json";

    private final String serverBaseUrl;
    private final HttpClient httpClient;
    private final ObjectMapper jsonMapper;
    private String authenticationToken;

    public ApiClient(String serverBaseUrl) {
        this.serverBaseUrl = serverBaseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(REQUEST_TIMEOUT)
                .build();
        this.jsonMapper = new ObjectMapper();
        this.jsonMapper.registerModule(new JavaTimeModule());
    }

    /**
     * Store the JWT token received after successful login.
     */
    public void setAuthenticationToken(String token) {
        this.authenticationToken = token;
    }

    /**
     * Clear the stored authentication token (on logout).
     */
    public void clearAuthenticationToken() {
        this.authenticationToken = null;
    }

    /**
     * Check if the client currently holds an authentication token.
     */
    public boolean isAuthenticated() {
        return authenticationToken != null && !authenticationToken.isBlank();
    }

    // ── HTTP Methods ────────────────────────────────────────────

    /**
     * Send a GET request and deserialise the response into the given type.
     */
    public <ResponseType> ApiResponse<ResponseType> get(String endpoint,
                                                         TypeReference<ResponseType> responseType) {
        HttpRequest request = buildGetRequest(endpoint);
        return executeRequest(request, responseType);
    }

    /**
     * Send a POST request with a JSON body and deserialise the response.
     */
    public <ResponseType> ApiResponse<ResponseType> post(String endpoint,
                                                          Object requestBody,
                                                          TypeReference<ResponseType> responseType) {
        HttpRequest request = buildPostRequest(endpoint, requestBody);
        return executeRequest(request, responseType);
    }

    /**
     * Send a PUT request with a JSON body and deserialise the response.
     */
    public <ResponseType> ApiResponse<ResponseType> put(String endpoint,
                                                         Object requestBody,
                                                         TypeReference<ResponseType> responseType) {
        HttpRequest request = buildPutRequest(endpoint, requestBody);
        return executeRequest(request, responseType);
    }

    /**
     * Send a DELETE request and deserialise the response.
     */
    public <ResponseType> ApiResponse<ResponseType> delete(String endpoint,
                                                            TypeReference<ResponseType> responseType) {
        HttpRequest request = buildDeleteRequest(endpoint);
        return executeRequest(request, responseType);
    }

    // ── Request Builders ────────────────────────────────────────

    private HttpRequest buildGetRequest(String endpoint) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(buildUri(endpoint))
                .GET()
                .timeout(REQUEST_TIMEOUT);
        addAuthorizationHeader(builder);
        return builder.build();
    }

    private HttpRequest buildPostRequest(String endpoint, Object requestBody) {
        String jsonBody = serializeToJson(requestBody);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(buildUri(endpoint))
                .header("Content-Type", CONTENT_TYPE_JSON)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(REQUEST_TIMEOUT);
        addAuthorizationHeader(builder);
        return builder.build();
    }

    private HttpRequest buildPutRequest(String endpoint, Object requestBody) {
        String jsonBody = serializeToJson(requestBody);
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(buildUri(endpoint))
                .header("Content-Type", CONTENT_TYPE_JSON)
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .timeout(REQUEST_TIMEOUT);
        addAuthorizationHeader(builder);
        return builder.build();
    }

    private HttpRequest buildDeleteRequest(String endpoint) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(buildUri(endpoint))
                .DELETE()
                .timeout(REQUEST_TIMEOUT);
        addAuthorizationHeader(builder);
        return builder.build();
    }

    // ── Helpers ──────────────────────────────────────────────────

    private URI buildUri(String endpoint) {
        return URI.create(serverBaseUrl + endpoint);
    }

    private void addAuthorizationHeader(HttpRequest.Builder requestBuilder) {
        if (isAuthenticated()) {
            requestBuilder.header("Authorization", "Bearer " + authenticationToken);
        }
    }

    private String serializeToJson(Object object) {
        try {
            return jsonMapper.writeValueAsString(object);
        } catch (IOException serializationError) {
            throw new RuntimeException("Failed to serialize request body to JSON", serializationError);
        }
    }

    private <ResponseType> ApiResponse<ResponseType> executeRequest(HttpRequest request,
                                                                     TypeReference<ResponseType> responseType) {
        try {
            HttpResponse<String> httpResponse = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return buildApiResponse(httpResponse, responseType);
        } catch (IOException connectionError) {
            return ApiResponse.failure("Connection error: " + connectionError.getMessage());
        } catch (InterruptedException interruptError) {
            Thread.currentThread().interrupt();
            return ApiResponse.failure("Request was interrupted");
        }
    }

    private <ResponseType> ApiResponse<ResponseType> buildApiResponse(HttpResponse<String> httpResponse,
                                                                       TypeReference<ResponseType> responseType) {
        int statusCode = httpResponse.statusCode();
        String responseBody = httpResponse.body();

        if (statusCode >= 200 && statusCode < 300) {
            return parseSuccessResponse(responseBody, responseType, statusCode);
        } else {
            return parseErrorResponse(responseBody, statusCode);
        }
    }

    private <ResponseType> ApiResponse<ResponseType> parseSuccessResponse(String responseBody,
                                                                           TypeReference<ResponseType> responseType,
                                                                           int statusCode) {
        try {
            ResponseType parsedBody = jsonMapper.readValue(responseBody, responseType);
            return ApiResponse.success(parsedBody, statusCode);
        } catch (IOException parseError) {
            return ApiResponse.failure("Failed to parse server response: " + parseError.getMessage());
        }
    }

    private <ResponseType> ApiResponse<ResponseType> parseErrorResponse(String responseBody, int statusCode) {
        try {
            Map<String, Object> errorMap = jsonMapper.readValue(responseBody, new TypeReference<>() {});
            String errorMessage = errorMap.getOrDefault("message", "Unknown error").toString();
            return ApiResponse.failure(errorMessage, statusCode);
        } catch (IOException parseError) {
            return ApiResponse.failure("Server returned status " + statusCode, statusCode);
        }
    }
}
