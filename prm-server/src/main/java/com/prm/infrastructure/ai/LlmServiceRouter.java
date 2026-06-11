package com.prm.infrastructure.ai;

import com.prm.application.service.LlmService;
import com.prm.application.service.SystemConfigService;
import com.prm.domain.exception.LlmException;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Runtime dispatcher that routes LLM calls to the correct provider based on
 * the {@code llm_provider} field in the system configuration table.
 *
 * <p>This bean is marked {@code @Primary} so Spring always injects it wherever
 * an {@link LlmService} is required (e.g. {@code AiService}). The underlying
 * provider beans ({@link GeminiLlmService}, {@link GroqLlmService}) are plain
 * {@code @Component}s and are never injected directly.
 *
 * <p>Provider selection happens at each call, meaning the Admin can switch
 * providers via Screen 3.5 and the change takes effect immediately — no
 * server restart needed.
 *
 * <p>Supported values for {@code llm_provider} (case-insensitive):
 * <ul>
 *   <li>{@code "Gemini"} → {@link GeminiLlmService}</li>
 *   <li>{@code "Groq"}   → {@link GroqLlmService}</li>
 * </ul>
 */
@Primary
@Service
public class LlmServiceRouter implements LlmService {

    private final GeminiLlmService geminiLlmService;
    private final GroqLlmService groqLlmService;
    private final SystemConfigService systemConfigService;

    public LlmServiceRouter(GeminiLlmService geminiLlmService,
                            GroqLlmService groqLlmService,
                            SystemConfigService systemConfigService) {
        this.geminiLlmService = geminiLlmService;
        this.groqLlmService = groqLlmService;
        this.systemConfigService = systemConfigService;
    }

    @Override
    public String generateContent(String prompt) {
        return resolveProvider().generateContent(prompt);
    }

    // ── Provider Resolution ────────────────────────────────────────

    private LlmService resolveProvider() {
        String provider = systemConfigService.getConfiguration().getLlmProvider();
        if (provider == null || provider.isBlank()) {
            return geminiLlmService;
        }
        return switch (provider.trim().toLowerCase()) {
            case "groq" -> groqLlmService;
            case "gemini" -> geminiLlmService;
            default -> throw new LlmException(
                    "Unknown LLM provider: \"" + provider + "\". Supported values: Gemini, Groq.");
        };
    }
}
