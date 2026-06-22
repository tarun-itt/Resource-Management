package com.prm.infrastructure.ai;

import com.prm.application.service.LlmService;
import com.prm.application.service.LlmProviderService;
import com.prm.domain.exception.LlmException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Runtime dispatcher that routes LLM calls to the correct provider based on
 * the {@code llm_provider} field in the system configuration table.
 *
 * <p>This bean is marked {@code @Primary} so Spring always injects it wherever
 * an {@link LlmService} is required (e.g. {@code AiService}). The underlying
 * provider beans ({@link GeminiLlmService}, {@link GroqLlmService},
 * {@link GemmaLlmService}) are plain {@code @Component}s and are never
 * injected directly.
 *
 * <p>Provider selection happens at each call, meaning the Admin can switch
 * providers via Screen 3.5 and the change takes effect immediately — no
 * server restart needed.
 *
 * <p><b>Fallback behaviour:</b> if the configured provider throws a
 * {@link LlmException}, the router automatically retries the same prompt with
 * each remaining configured provider in turn. Only if every provider fails is
 * the last exception rethrown (and {@code AiService} will then surface the
 * static fallback message to the caller).
 *
 * <p>Supported values for {@code llm_provider} (case-insensitive):
 * <ul>
 *   <li>{@code "Gemini"} → {@link GeminiLlmService}</li>
 *   <li>{@code "Groq"}   → {@link GroqLlmService}</li>
 *   <li>{@code "Gemma"}  → {@link GemmaLlmService} (only included when
 *       {@code prm.llm.gemma.url} is configured)</li>
 * </ul>
 */
@Primary
@Service
public class LlmServiceRouter implements LlmService {

    private static final Logger log = LoggerFactory.getLogger(LlmServiceRouter.class);

    private final GeminiLlmService geminiLlmService;
    private final GroqLlmService groqLlmService;
    private final GemmaLlmService gemmaLlmService;
    private final LlmProviderService llmProviderService;

    public LlmServiceRouter(GeminiLlmService geminiLlmService,
                            GroqLlmService groqLlmService,
                            GemmaLlmService gemmaLlmService,
                            LlmProviderService llmProviderService) {
        this.geminiLlmService = geminiLlmService;
        this.groqLlmService = groqLlmService;
        this.gemmaLlmService = gemmaLlmService;
        this.llmProviderService = llmProviderService;
    }

    @Override
    public String generateContent(String prompt) {
        List<LlmService> chain = buildFallbackChain();
        LlmException lastException = null;

        for (LlmService provider : chain) {
            try {
                return provider.generateContent(prompt);
            } catch (LlmException e) {
                lastException = e;
                String providerName = provider.getClass().getSimpleName();
                log.warn("LLM provider {} failed: {}. Trying next provider in fallback chain.", providerName, e.getMessage());
            }
        }

        throw lastException; // all providers exhausted — AiService will surface the static message
    }

    // ── Provider Chain ─────────────────────────────────────────────

    /**
     * Builds an ordered list of providers to try.
     * The configured provider is always first; the remaining providers follow
     * in a fixed fallback order (Gemini → Groq → Gemma), skipping the primary
     * and any provider that is not configured (e.g. Gemma without a URL).
     */
    private List<LlmService> buildFallbackChain() {
        String activeName = llmProviderService.getActiveProvider().getName();
        LlmService primary = resolvePrimary(activeName);

        List<LlmService> chain = new ArrayList<>();
        chain.add(primary);

        // Add remaining cloud providers as fallbacks
        addIfAbsent(chain, primary, geminiLlmService);
        addIfAbsent(chain, primary, groqLlmService);

        // Include Gemma only if it has a base URL configured
        boolean gemmaConfigured = llmProviderService.getAllProviders().stream()
                .anyMatch(p -> "Gemma".equalsIgnoreCase(p.getName()) && p.getBaseUrl() != null);
        if (gemmaConfigured) {
            addIfAbsent(chain, primary, gemmaLlmService);
        }

        return chain;
    }

    private LlmService resolvePrimary(String provider) {
        if (provider == null || provider.isBlank()) {
            return geminiLlmService;
        }
        return switch (provider.trim().toLowerCase()) {
            case "groq"   -> groqLlmService;
            case "gemini" -> geminiLlmService;
            case "gemma"  -> gemmaLlmService;
            default -> throw new LlmException(
                    "Unknown LLM provider: \"" + provider + "\". Supported values: Gemini, Groq, Gemma.");
        };
    }

    private void addIfAbsent(List<LlmService> chain, LlmService primary, LlmService candidate) {
        if (candidate != primary) {
            chain.add(candidate);
        }
    }
}
