package dev.ktool.codingagent

import kotlinx.serialization.json.JsonElement

/**
 * A request to execute a coding task.
 *
 * @property prompt The prompt / instructions to send to the agent.
 * @property sessionId Optional existing session identifier. When provided the existing session is reused.
 * @property model Optional model reference to override the agent default.
 * @property credentials Optional credentials used to authenticate with the LLM provider for this request.
 * @property streaming Hint that the caller prefers a streaming response. Backends may ignore this.
 * @property parameters Optional backend-specific parameters (temperature, maxTokens, etc.) passed
 *   as a backend-escape-hatch without polluting the core type.
 */
data class AgentRequest(
    val prompt: String,
    val sessionId: String? = null,
    val model: ModelRef? = null,
    val credentials: LlmCredentials? = null,
    val streaming: Boolean = false,
    val parameters: Map<String, JsonElement>? = null,
)
