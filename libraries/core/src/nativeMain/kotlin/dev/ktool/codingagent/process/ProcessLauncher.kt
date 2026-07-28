package dev.ktool.codingagent.process

/**
 * Platform-specific entry point for starting native child processes.
 */
@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
internal expect object ProcessLauncher {

    /**
     * Starts [command] and returns a handle to the running process.
     *
     * @param command The executable and its arguments.
     * @param captureText If `true`, stdin/stdout are exposed as text channels.
     * @param environment Additional environment variables to set for the process.
     * @return A [NativeAgentProcess] or [NativeTextAgentProcess] handle.
     */
    fun start(command: List<String>, captureText: Boolean, environment: Map<String, String> = emptyMap()): NativeAgentProcess
}
