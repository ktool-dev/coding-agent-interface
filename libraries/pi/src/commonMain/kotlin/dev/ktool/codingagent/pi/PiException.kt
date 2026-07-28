package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentException
import dev.ktool.codingagent.AgentDownloadException
import dev.ktool.codingagent.AgentProcessException

/**
 * Base exception for Pi backend errors.
 */
typealias PiException = AgentException

/**
 * Thrown when starting or communicating with a Pi process fails.
 */
typealias PiProcessException = AgentProcessException

/**
 * Thrown when downloading or installing the Pi CLI fails.
 */
typealias PiDownloadException = AgentDownloadException
