package dev.ktool.codingagent

/**
 * Base exception for coding-agent backend errors.
 */
open class AgentException(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/**
 * Thrown when downloading or installing an agent binary fails.
 */
class AgentDownloadException(
    message: String,
    cause: Throwable? = null,
) : AgentException(message, cause)

/**
 * Thrown when starting or communicating with an agent process fails.
 */
class AgentProcessException(
    message: String,
    cause: Throwable? = null,
) : AgentException(message, cause)
