package dev.ktool.codingagent

/**
 * Handle to a running agent process.
 *
 * Implementations are returned by backend-specific process starters and expose the
 * common lifecycle operations needed to monitor and stop a process.
 */
interface AgentProcess {

    /**
     * Indicates whether the process is still running.
     */
    val isRunning: Boolean

    /**
     * The exit code of the process, or `null` if it has not exited yet.
     */
    val exitCode: Int?

    /**
     * Requests the process to terminate.
     *
     * @return `true` if the process was terminated, `false` otherwise.
     */
    suspend fun stop(): Boolean
}
