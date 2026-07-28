@file:OptIn(ExperimentalForeignApi::class)

package dev.ktool.codingagent.process

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.refTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import platform.posix.ECHILD
import platform.posix.SIGKILL
import platform.posix.SIGTERM
import platform.posix.WNOHANG
import platform.posix.errno
import platform.posix.kill
import platform.posix.pid_t
import platform.posix.waitpid
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * POSIX-specific process handle backed by a `pid_t`.
 */
internal class PosixProcessHandle(
    private val pid: pid_t,
) : ProcessHandle {

    private var reapedExitCode: Int? = null

    override fun isAlive(): Boolean {
        return exitCode() == null
    }

    override fun exitCode(): Int? {
        reapedExitCode?.let { return it }
        return pollExitCode()
    }

    override suspend fun terminate(gracePeriod: Duration): Boolean {
        return withContext(Dispatchers.Default) {
            if (!isAlive()) return@withContext true

            kill(pid, SIGTERM)

            val deadline = TimeSource.Monotonic.markNow() + gracePeriod
            while (TimeSource.Monotonic.markNow() < deadline) {
                if (!isAlive()) return@withContext true
                delay(100)
            }

            kill(pid, SIGKILL)
            reap()
            true
        }
    }

    private fun pollExitCode(): Int? {
        val status = IntArray(1)
        val result = waitpid(pid, status.refTo(0), WNOHANG)
        return when {
            result == pid -> {
                val code = if (wIfExited(status[0])) {
                    wExitStatus(status[0])
                } else {
                    -1
                }
                reapedExitCode = code
                code
            }
            result == 0 -> null
            result == -1 && errno == ECHILD -> {
                reapedExitCode = -1
                -1
            }
            else -> null
        }
    }

    private fun reap() {
        val status = IntArray(1)
        waitpid(pid, status.refTo(0), 0)
    }

    private fun wIfExited(status: Int): Boolean = (status and 0x7F) == 0

    private fun wExitStatus(status: Int): Int = (status and 0xFF00) shr 8
}
