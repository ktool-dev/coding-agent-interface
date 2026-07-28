package dev.ktool.codingagent

/**
 * A single event emitted by a coding agent while processing a request.
 */
sealed class AgentEvent {

    /**
     * A chunk of text produced by the agent. Multiple [TextDelta] events for one
     * execution should be concatenated to produce the final response.
     */
    data class TextDelta(val delta: String) : AgentEvent()

    /**
     * The agent has started invoking a tool.
     */
    data class ToolCallStarted(
        val id: String,
        val name: String,
        val arguments: String,
    ) : AgentEvent()

    /**
     * A tool invocation has finished.
     */
    data class ToolCallFinished(
        val id: String,
        val result: String,
    ) : AgentEvent()

    /**
     * A reasoning / thinking trace emitted by the model.
     */
    data class ReasoningDelta(val delta: String) : AgentEvent()

    /**
     * A non-fatal status message from the agent runtime.
     */
    data class Status(val message: String) : AgentEvent()

    /**
     * The execution has finished. This event is always emitted exactly once
     * and is followed by completion of the flow.
     */
    data class Finished(val result: AgentResult) : AgentEvent()
}
