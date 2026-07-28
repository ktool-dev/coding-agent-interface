package dev.ktool.codingagent

/**
 * Credentials used to authenticate an agent with an LLM provider.
 *
 * Implementations are intentionally sealed to the common patterns used by
 * LLM providers (API keys and bearer tokens). Backends translate these values
 * into the transport-specific mechanism required by the provider, such as an
 * environment variable, request header, or configuration file entry.
 */
public sealed interface LlmCredentials {
    /**
     * The LLM provider identifier (e.g. "openai", "anthropic").
     */
    public val provider: String
}

/**
 * API-key based credentials for an LLM provider.
 *
 * @property provider The LLM provider identifier.
 * @property key The secret API key.
 */
public data class ApiKeyLlmCredentials(
    override val provider: String,
    val key: String,
) : LlmCredentials

/**
 * Bearer-token based credentials for an LLM provider.
 *
 * @property provider The LLM provider identifier.
 * @property token The secret bearer token.
 */
public data class BearerTokenLlmCredentials(
    override val provider: String,
    val token: String,
) : LlmCredentials
