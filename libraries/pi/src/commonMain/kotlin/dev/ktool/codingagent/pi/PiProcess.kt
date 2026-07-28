package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentProcessFactory
import dev.ktool.codingagent.TextAgentProcess

/**
 * Handle to a running Pi RPC process.
 */
typealias PiProcess = TextAgentProcess

/**
 * Creates a [PiProcess] for a given command line.
 */
typealias PiProcessFactory = AgentProcessFactory<TextAgentProcess>

/**
 * Returns a platform-specific [PiProcessFactory].
 */
internal expect fun defaultPiProcessFactory(): PiProcessFactory
