package dev.ktool.codingagent

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * Generic coding-agent interface. Implementations can talk to OpenCode through HTTP,
 * run a local process, or wrap any other backend.
 */
interface CodingAgent {

    /**
     * Execute the given request and return the agent's response.
     *
     * @param request The request to execute.
     * @return The result of the execution.
     */
    suspend fun execute(request: AgentRequest): AgentResult

    /**
     * Execute the given request and emit a stream of [AgentEvent]s.
     *
     * The default implementation collects the entire stream and returns the
     * [AgentEvent.Finished] result. Backends that support true streaming should
     * override this method.
     *
     * @param request The request to execute.
     * @return A [Flow] of [AgentEvent] representing the execution progress.
     */
    fun executeStream(request: AgentRequest): Flow<AgentEvent> = flow {
        emit(AgentEvent.Finished(execute(request)))
    }
}

/**
 * Collects a stream of [AgentEvent]s into a single [AgentResult].
 *
 * [AgentEvent.TextDelta] events are concatenated in order. If a [AgentEvent.Finished]
 * event is emitted, its [AgentResult] is returned and any collected text is ignored.
 * If no [AgentEvent.Finished] event is emitted, an [AgentResult] containing the
 * collected text and an empty session id is returned.
 */
suspend fun Flow<AgentEvent>.toAgentResult(): AgentResult {
    val text = StringBuilder()
    var result: AgentResult? = null
    collect { event ->
        when (event) {
            is AgentEvent.TextDelta -> text.append(event.delta)
            is AgentEvent.Finished -> result = event.result
            else -> { /* ignored */ }
        }
    }
    return result ?: AgentResult(text = text.toString(), sessionId = "")
}
