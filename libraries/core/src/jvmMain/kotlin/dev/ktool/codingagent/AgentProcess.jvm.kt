package dev.ktool.codingagent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * JVM implementation of [AgentProcess] backed by a [Process].
 */
public open class JvmAgentProcess(
    private val process: Process,
) : AgentProcess {

    override val isRunning: Boolean
        get() = process.isAlive

    override val exitCode: Int?
        get() = if (process.isAlive) null else process.exitValue()

    override suspend fun stop(): Boolean {
        return withContext(Dispatchers.IO) {
            process.destroy()
            if (process.waitFor(10, TimeUnit.SECONDS)) {
                true
            } else {
                process.destroyForcibly().waitFor(10, TimeUnit.SECONDS)
            }
        }
    }
}

/**
 * JVM implementation of [TextAgentProcess] backed by a [Process].
 */
public class JvmTextAgentProcess(
    process: Process,
) : JvmAgentProcess(process), TextAgentProcess {

    private val writer = process.outputStream.bufferedWriter()
    private val reader = process.inputStream.bufferedReader()

    override suspend fun writeLine(line: String) {
        withContext(Dispatchers.IO) {
            writer.write(line)
            writer.newLine()
            writer.flush()
        }
    }

    override suspend fun readLine(): String? {
        return withContext(Dispatchers.IO) {
            reader.readLine()
        }
    }

    override suspend fun stop(): Boolean {
        return try {
            withContext(Dispatchers.IO) {
                runCatching { writer.close() }
                runCatching { reader.close() }
            }
            super.stop()
        } catch (e: Exception) {
            throw AgentProcessException("Failed to stop process", e)
        }
    }
}

public actual fun defaultAgentProcessFactory(): AgentProcessFactory<AgentProcess> =
    object : AgentProcessFactory<AgentProcess> {
        override fun start(command: List<String>): AgentProcess = startJvmAgentProcess(command)
        override fun start(command: List<String>, environment: Map<String, String>): AgentProcess =
            startJvmAgentProcess(command, environment)
    }

public actual fun defaultTextAgentProcessFactory(): AgentProcessFactory<TextAgentProcess> =
    object : AgentProcessFactory<TextAgentProcess> {
        override fun start(command: List<String>): TextAgentProcess = startJvmTextAgentProcess(command)
        override fun start(command: List<String>, environment: Map<String, String>): TextAgentProcess =
            startJvmTextAgentProcess(command, environment)
    }

internal fun startJvmAgentProcess(command: List<String>, environment: Map<String, String> = emptyMap()): JvmAgentProcess {
    return try {
        val processBuilder = ProcessBuilder(command)
        if (environment.isNotEmpty()) {
            processBuilder.environment().putAll(environment)
        }
        JvmAgentProcess(processBuilder.start())
    } catch (e: Exception) {
        throw AgentProcessException("Failed to start process: ${command.joinToString(" ")}", e)
    }
}

internal fun startJvmTextAgentProcess(command: List<String>, environment: Map<String, String> = emptyMap()): JvmTextAgentProcess {
    return try {
        val processBuilder = ProcessBuilder(command)
        if (environment.isNotEmpty()) {
            processBuilder.environment().putAll(environment)
        }
        JvmTextAgentProcess(processBuilder.start())
    } catch (e: Exception) {
        throw AgentProcessException("Failed to start process: ${command.joinToString(" ")}", e)
    }
}
