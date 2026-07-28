package dev.ktool.codingagent.example

import dev.ktool.codingagent.AgentEvent
import dev.ktool.codingagent.AgentRequest
import dev.ktool.codingagent.AgentResult
import dev.ktool.codingagent.CodingAgent
import dev.ktool.codingagent.opencode.OpenCodeHttpAgent
import dev.ktool.codingagent.pi.PiAgent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking

/**
 * Small CLI that demonstrates the coding-agent library.
 *
 * Usage:
 *   ./gradlew :example-jvm:run --args="demo"
 *   ./gradlew :example-jvm:run --args="opencode 'Refactor this function'"
 *   ./gradlew :example-jvm:run --args="pi 'Write a unit test'"
 *
 * Environment variables:
 *   OPENCODE_BASE_URL - OpenCode server base URL (defaults to http://127.0.0.1:4096)
 *   PI_EXECUTABLE     - Pi CLI executable (defaults to "pi")
 */
fun main(args: Array<String>) = runBlocking {
    val backend = args.getOrNull(0)?.lowercase() ?: "demo"
    val prompt = args.getOrNull(1)
        ?: "Write a short Kotlin function that reverses a string."

    val agent: CodingAgent = when (backend) {
        "opencode" -> createOpenCodeAgent()
        "pi" -> createPiAgent()
        "demo" -> DemoAgent()
        else -> {
            println("Unknown backend: $backend")
            println("Usage: example-jvm <opencode|pi|demo> [prompt]")
            return@runBlocking
        }
    }

    println("Backend: $backend")
    println("Prompt: $prompt")
    println()

    println("== Request/response API ==")
    val result = agent.execute(AgentRequest(prompt = prompt))
    println("Session id: ${result.sessionId}")
    println("Response:\n${result.text}")
    println()

    println("== Streaming API ==")
    agent.executeStream(AgentRequest(prompt = prompt, streaming = true)).collect { event ->
        when (event) {
            is AgentEvent.TextDelta -> print(event.delta)
            is AgentEvent.ReasoningDelta -> print("[thinking] ${event.delta}")
            is AgentEvent.Status -> println("[status] ${event.message}")
            is AgentEvent.ToolCallStarted -> println(
                "[tool started] ${event.name} id=${event.id}"
            )
            is AgentEvent.ToolCallFinished -> println(
                "[tool finished] id=${event.id} -> ${event.result}"
            )
            is AgentEvent.Finished -> println(
                "[finished] session=${event.result.sessionId}"
            )
        }
    }

    (agent as? AutoCloseable)?.close()
}

private fun createOpenCodeAgent(): CodingAgent {
    val baseUrl = System.getenv("OPENCODE_BASE_URL") ?: OpenCodeHttpAgent.DEFAULT_BASE_URL
    return OpenCodeHttpAgent(baseUrl = baseUrl)
}

private fun createPiAgent(): CodingAgent {
    val executable = System.getenv("PI_EXECUTABLE") ?: "pi"
    return PiAgent(executable = executable)
}

/**
 * In-memory agent that simulates streaming events. Useful for running the example
 * without an external OpenCode server or Pi CLI.
 */
private class DemoAgent : CodingAgent {

    override suspend fun execute(request: AgentRequest): AgentResult {
        val text = buildResponse(request.prompt)
        return AgentResult(text = text, sessionId = "demo-${request.prompt.hashCode()}")
    }

    override fun executeStream(request: AgentRequest): Flow<AgentEvent> = flow {
        emit(AgentEvent.Status("Demo agent is working on the request..."))

        val words = buildResponse(request.prompt).split(" ")
        val builder = StringBuilder()
        words.forEach { word ->
            delay(50)
            val delta = "$word "
            builder.append(delta)
            emit(AgentEvent.TextDelta(delta))
        }

        emit(
            AgentEvent.Finished(
                AgentResult(
                    text = builder.toString().trim(),
                    sessionId = "demo-${request.prompt.hashCode()}",
                )
            )
        )
    }

    private fun buildResponse(prompt: String): String =
        "Demo response for: \"$prompt\". Try the opencode or pi backends for real agent output."
}
