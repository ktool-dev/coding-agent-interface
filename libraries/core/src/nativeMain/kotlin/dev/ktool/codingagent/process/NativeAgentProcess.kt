package dev.ktool.codingagent.process

import dev.ktool.codingagent.AgentProcess
import dev.ktool.codingagent.TextAgentProcess
import kotlin.time.Duration.Companion.seconds

/**
 * Common native implementation of [AgentProcess].
 */
internal open class NativeAgentProcess(
    private val handle: ProcessHandle,
) : AgentProcess {

    override val isRunning: Boolean
        get() = handle.isAlive()

    override val exitCode: Int?
        get() = handle.exitCode()

    override suspend fun stop(): Boolean {
        return handle.terminate(gracePeriod = 10.seconds)
    }
}

/**
 * Common native implementation of [TextAgentProcess].
 */
internal class NativeTextAgentProcess(
    handle: ProcessHandle,
    private val stdin: WriteChannel,
    private val stdout: ReadChannel,
) : NativeAgentProcess(handle), TextAgentProcess {

    override suspend fun writeLine(line: String) {
        stdin.writeStringUtf8(line)
        stdin.writeByte('\n'.code.toByte())
        stdin.flush()
    }

    override suspend fun readLine(): String? {
        return stdout.readLine()
    }

    override suspend fun stop(): Boolean {
        runCatching { stdin.close() }
        runCatching { stdout.close() }
        return super.stop()
    }
}
