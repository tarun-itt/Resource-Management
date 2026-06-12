-- ===================================================================
-- V5__per_provider_api_keys.sql
-- PRM Tool — Dynamic LLM provider configuration
--
-- Replaces the single shared llm_api_key / llm_provider / gemma_url
-- rows in system_config with a dedicated llm_providers table.
--
-- Each row represents one LLM provider (Gemini, Groq, Gemma, or any
-- future provider an admin adds). Exactly one row has is_active = TRUE
-- at any time.
--
-- Benefits:
--   • Switching providers does NOT overwrite another provider's key.
--   • Admin can pre-configure all provider keys and just activate one.
--   • Future: admin can add entirely new providers via the UI with no
--     code change to the config layer.
-- ===================================================================

CREATE TABLE llm_providers (
    id         SERIAL       PRIMARY KEY,
    name       VARCHAR(50)  NOT NULL UNIQUE,
    base_url   VARCHAR(500),
    api_key    TEXT,
    is_active  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Seed known providers ──────────────────────────────────────────
-- Gemini: migrate existing api key from system_config; mark active.
INSERT INTO llm_providers (name, base_url, api_key, is_active)
VALUES (
    'Gemini',
    'https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent',
    (SELECT value FROM system_config WHERE key = 'llm_api_key'),
    TRUE
);

INSERT INTO llm_providers (name, base_url, api_key, is_active)
VALUES (
    'Groq',
    'https://api.groq.com/openai/v1/chat/completions',
    '',
    FALSE
);

INSERT INTO llm_providers (name, base_url, api_key, is_active)
VALUES (
    'Gemma',
    (SELECT COALESCE(NULLIF(value, ''), NULL) FROM system_config WHERE key = 'gemma_url'),
    '',
    FALSE
);

-- ── Clean up old provider keys from system_config ────────────────
DELETE FROM system_config WHERE key IN ('llm_provider', 'llm_api_key', 'gemma_url');
