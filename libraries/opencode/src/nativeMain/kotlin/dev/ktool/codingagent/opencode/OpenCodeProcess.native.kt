package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.defaultAgentProcessFactory

internal actual fun startProcess(
    binaryPath: String,
    args: List<String>,
    environment: Map<String, String>,
): OpenCodeProcess {
    return defaultAgentProcessFactory().start(listOf(binaryPath) + args, environment)
}
