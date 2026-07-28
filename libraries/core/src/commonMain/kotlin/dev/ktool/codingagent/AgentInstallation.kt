package dev.ktool.codingagent

/**
 * Represents an installed agent binary.
 *
 * @property version The installed version.
 * @property binaryPath The absolute path to the executable.
 */
data class AgentInstallation(
    val version: String,
    val binaryPath: String,
)
