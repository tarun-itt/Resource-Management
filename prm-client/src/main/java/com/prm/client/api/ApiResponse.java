package com.prm.client.api;

/**
 * Wraps the result of an API call, carrying either a successful
 * response body or an error message. This avoids throwing exceptions
 * for expected HTTP errors (4xx/5xx) and keeps control flow clean.
 *
 * @param <ResponseType> the type of the deserialized response body
 */
public class ApiResponse<ResponseType> {

    private final boolean successful;
    private final ResponseType body;
    private final String errorMessage;
    private final int statusCode;

    private ApiResponse(boolean successful, ResponseType body, String errorMessage, int statusCode) {
        this.successful = successful;
        this.body = body;
        this.errorMessage = errorMessage;
        this.statusCode = statusCode;
    }

    /**
     * Create a successful response wrapping the parsed body.
     */
    public static <ResponseType> ApiResponse<ResponseType> success(ResponseType body, int statusCode) {
        return new ApiResponse<>(true, body, null, statusCode);
    }

    /**
     * Create a failed response with an error message and status code.
     */
    public static <ResponseType> ApiResponse<ResponseType> failure(String errorMessage, int statusCode) {
        return new ApiResponse<>(false, null, errorMessage, statusCode);
    }

    /**
     * Create a failed response for connection-level errors (no status code).
     */
    public static <ResponseType> ApiResponse<ResponseType> failure(String errorMessage) {
        return new ApiResponse<>(false, null, errorMessage, -1);
    }

    public boolean isSuccessful() {
        return successful;
    }

    public ResponseType getBody() {
        return body;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
