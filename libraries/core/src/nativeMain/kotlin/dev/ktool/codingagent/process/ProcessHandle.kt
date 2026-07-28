package dev.ktool.codingagent.process

import kotlin.time.Duration

/**
 * Platform-independent handle to a running child process.
 */
internal interface ProcessHandle {

    /**
     * Returns `true` while the child process has not yet exited.
     */
    fun isAlive(): Boolean

    /**
     * Returns the exit code if the process has exited, or `null` otherwise.
     */
    fun exitCode(): Int?

    /**
     * Requests the process to terminate, first gracefully and then forcibly.
     *
     * @return `true` if the process was terminated.
     */
    suspend fun terminate(gracePeriod: Duration): Boolean
}
