package dev.ktool.codingagent

/**
 * Result of a single agent execution.
 *
 * @property text The text response returned by the agent.
 * @property sessionId The session identifier that can be used to continue the conversation.
 */
data class AgentResult(
    val text: String,
    val sessionId: String,
)
