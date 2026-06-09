package com.prm.domain.exception;

/**
 * Thrown when an LLM provider call fails — bad API key, network error,
 * quota exceeded, or an unexpected response shape.
 */
public class LlmException extends RuntimeException {

    public LlmException(String message) {
        super(message);
    }

    public LlmException(String message, Throwable cause) {
        super(message, cause);
    }
}
