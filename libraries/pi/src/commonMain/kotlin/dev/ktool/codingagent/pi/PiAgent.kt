package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentEvent
import dev.ktool.codingagent.AgentRequest
import dev.ktool.codingagent.AgentResult
import dev.ktool.codingagent.CodingAgent
import dev.ktool.codingagent.pi.dto.GetStateCommand
import dev.ktool.codingagent.pi.dto.PromptCommand
import dev.ktool.codingagent.pi.dto.errorMessage
import dev.ktool.codingagent.pi.dto.isErrorResponse
import dev.ktool.codingagent.pi.dto.isResponse
import dev.ktool.codingagent.pi.dto.parseJsonObject
import dev.ktool.codingagent.pi.dto.piJson
import dev.ktool.codingagent.pi.dto.sessionId
import dev.ktool.codingagent.pi.dto.textDelta
import dev.ktool.codingagent.pi.dto.type
import dev.ktool.codingagent.toAgentResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.encodeToString

/**
 * RPC implementation of [CodingAgent] that talks to the Pi coding agent CLI.
 *
 * The Pi executable is spawned in `--mode rpc` for each [execute] call. Prompts are sent as
 * JSONL commands over stdin and the resulting events are read from stdout. The final text is
 * assembled from `text_delta` events. When no existing session is supplied, the agent queries
 * Pi for the newly created session id.
 *
 * @property executable The Pi CLI executable, defaulting to `pi`.
 * @property defaultArgs Additional arguments passed to every Pi invocation. Do not include
 *   `--mode rpc` here; the agent adds it automatically.
 * @property processFactory Factory used to spawn the Pi process. The default factory uses
 *   `ProcessBuilder` on JVM; Kotlin/Native targets are not yet supported and throw at runtime.
 */
class PiAgent(
    private val executable: String = "pi",
    private val defaultArgs: List<String> = emptyList(),
    private val processFactory: PiProcessFactory = defaultPiProcessFactory(),
) : CodingAgent {

    /**
     * Creates a [PiAgent] that uses the binary from a [PiInstallation].
     *
     * @param installation The installed Pi CLI to use.
     * @param defaultArgs Additional arguments passed to every Pi invocation.
     * @param processFactory Factory used to spawn the Pi process.
     */
    constructor(
        installation: PiInstallation,
        defaultArgs: List<String> = emptyList(),
        processFactory: PiProcessFactory = defaultPiProcessFactory(),
    ) : this(
        executable = installation.binaryPath,
        defaultArgs = defaultArgs,
        processFactory = processFactory,
    )

    override suspend fun execute(request: AgentRequest): AgentResult =
        executeStream(request).toAgentResult()

    override fun executeStream(request: AgentRequest): Flow<AgentEvent> = flow {
        val command = buildCommand(request)
        val process = processFactory.start(command)

        try {
            val prompt = PromptCommand(message = request.prompt)
            process.writeLine(piJson.encodeToString(prompt))

            val responseBuilder = StringBuilder()
            var settled = false
            while (process.isRunning && !settled) {
                val line = process.readLine() ?: break
                if (line.isBlank()) continue

                val record = parseJsonObject(line)
                if (record.isErrorResponse()) {
                    throw PiProcessException(
                        "Pi command failed: ${record.errorMessage() ?: "unknown error"}"
                    )
                }

                when (record.type()) {
                    "message_update" -> record.textDelta()?.let {
                        responseBuilder.append(it)
                        emit(AgentEvent.TextDelta(it))
                    }

                    "agent_settled" -> settled = true
                    else -> { /* ignore other events and responses */ }
                }
            }

            val sessionId = request.sessionId ?: readSessionId(process)
            emit(
                AgentEvent.Finished(
                    AgentResult(
                        text = responseBuilder.toString(),
                        sessionId = sessionId,
                    )
                )
            )
        } finally {
            process.stop()
        }
    }

    private fun buildCommand(request: AgentRequest): List<String> {
        val args = mutableListOf<String>()
        args += defaultArgs
        args += "--mode"
        args += "rpc"
        request.sessionId?.let {
            args += "--session"
            args += it
        }
        request.model?.let {
            args += "--model"
            args += it.toString()
        }
        return listOf(executable) + args
    }

    private suspend fun readSessionId(process: PiProcess): String {
        process.writeLine(piJson.encodeToString(GetStateCommand()))
        while (process.isRunning) {
            val line = process.readLine() ?: break
            if (line.isBlank()) continue

            val record = parseJsonObject(line)
            if (record.isErrorResponse()) {
                throw PiProcessException(
                    "Pi get_state failed: ${record.errorMessage() ?: "unknown error"}"
                )
            }

            if (record.isResponse("get_state")) {
                return record.sessionId()
                    ?: throw PiProcessException("Pi get_state response did not contain a sessionId")
            }
        }
        throw PiProcessException("Pi process ended before returning a sessionId")
    }
}
