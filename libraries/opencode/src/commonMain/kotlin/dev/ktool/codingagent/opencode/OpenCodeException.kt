package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.AgentException
import dev.ktool.codingagent.AgentDownloadException
import dev.ktool.codingagent.AgentProcessException

/**
 * Base exception for OpenCode management errors.
 */
typealias OpenCodeException = AgentException

/**
 * Thrown when downloading or installing an OpenCode distribution fails.
 */
typealias OpenCodeDownloadException = AgentDownloadException

/**
 * Thrown when starting or managing an OpenCode process fails.
 */
typealias OpenCodeProcessException = AgentProcessException
