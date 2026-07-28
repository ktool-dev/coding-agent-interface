package dev.ktool.codingagent.pi

import dev.ktool.codingagent.AgentEvent
import dev.ktool.codingagent.AgentRequest
import dev.ktool.codingagent.AgentResult
import dev.ktool.codingagent.ModelRef
import dev.ktool.codingagent.toAgentResult
import dev.ktool.kotest.BddSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.toList

class PiAgentSpec : BddSpec({

    "executing a request that creates a new session" {
        Given("a fake Pi process that streams a response and reports state")
        val sessionId = "pi-session-123"
        val responseText = "Hello, world!"
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":true}""",
                """{"type":"agent_start"}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":"Hello,"}}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":" world!"}}""",
                """{"type":"agent_settled"}""",
                """{"type":"response","command":"get_state","success":true,"data":{"sessionId":"$sessionId"}}""",
            ),
        )
        val agent = PiAgent(processFactory = PiProcessFactory { process })

        When("a request is executed")
        val result = agent.execute(AgentRequest(prompt = "Say hello"))

        Then("the streamed text and newly created session id are returned")
        result.text shouldBe responseText
        result.sessionId shouldBe sessionId
        process.writtenLines.first() shouldBe """{"type":"prompt","message":"Say hello"}"""
        process.writtenLines.last() shouldBe """{"type":"get_state"}"""
    }

    "continuing an existing session" {
        Given("a fake Pi process and an existing session id")
        val sessionId = "pi-session-existing"
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":true}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":"Continuing..."}}""",
                """{"type":"agent_settled"}""",
            ),
        )
        val agent = PiAgent(processFactory = PiProcessFactory { process })

        When("a request with an existing session id is executed")
        val result = agent.execute(
            AgentRequest(
                prompt = "Continue",
                sessionId = sessionId,
            )
        )

        Then("the response is returned and no state command is issued")
        result.text shouldBe "Continuing..."
        result.sessionId shouldBe sessionId
        process.writtenLines.none { it.contains("get_state") } shouldBe true
    }

    "overriding the model" {
        Given("a fake Pi process that records the command")
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":true}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":"ok"}}""",
                """{"type":"agent_settled"}""",
                """{"type":"response","command":"get_state","success":true,"data":{"sessionId":"model-session"}}""",
            ),
        )
        var capturedCommand: List<String>? = null
        val agent = PiAgent(
            processFactory = PiProcessFactory { command ->
                capturedCommand = command
                process
            }
        )

        When("a request with a model is executed")
        agent.execute(
            AgentRequest(
                prompt = "Use a specific model",
                model = ModelRef("anthropic", "claude-sonnet-4"),
            )
        )

        Then("the command includes the provider and model")
        capturedCommand shouldBe listOf(
            "pi",
            "--mode",
            "rpc",
            "--model",
            "anthropic/claude-sonnet-4",
        )
    }

    "handling an error response" {
        Given("a fake Pi process that returns a failed prompt response")
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":false,"error":"missing API key"}""",
            ),
        )
        val agent = PiAgent(processFactory = PiProcessFactory { process })

        When("the request is executed")
        val exception = shouldThrow<PiProcessException> {
            agent.execute(AgentRequest(prompt = "Say hello"))
        }

        Then("a PiProcessException is thrown with the error message")
        exception.message shouldBe "Pi command failed: missing API key"
    }

    "streaming a response" {
        Given("a fake Pi process that streams text deltas")
        val sessionId = "pi-session-stream"
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":true}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":"Hello,"}}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":" world!"}}""",
                """{"type":"agent_settled"}""",
                """{"type":"response","command":"get_state","success":true,"data":{"sessionId":"$sessionId"}}""",
            ),
        )
        val agent = PiAgent(processFactory = PiProcessFactory { process })

        When("executeStream is collected")
        val events = agent.executeStream(AgentRequest(prompt = "Say hello")).toList()

        Then("text deltas and a finished event are emitted")
        events shouldBe listOf(
            AgentEvent.TextDelta("Hello,"),
            AgentEvent.TextDelta(" world!"),
            AgentEvent.Finished(AgentResult("Hello, world!", sessionId)),
        )
    }

    "collecting a streamed response to a result" {
        Given("a fake Pi process that streams text deltas")
        val sessionId = "pi-session-collect"
        val process = FakePiProcess(
            responses = listOf(
                """{"type":"response","command":"prompt","success":true}""",
                """{"type":"message_update","assistantMessageEvent":{"type":"text_delta","contentIndex":0,"delta":"Done"}}""",
                """{"type":"agent_settled"}""",
                """{"type":"response","command":"get_state","success":true,"data":{"sessionId":"$sessionId"}}""",
            ),
        )
        val agent = PiAgent(processFactory = PiProcessFactory { process })

        When("executeStream is collected to a result")
        val result = agent.executeStream(AgentRequest(prompt = "Work")).toAgentResult()

        Then("the assembled text and session id are returned")
        result shouldBe AgentResult("Done", sessionId)
    }
})

/**
 * Test double for [PiProcess] that replays pre-canned JSONL lines and records writes.
 */
private class FakePiProcess(responses: List<String>) : PiProcess {

    private val channel = Channel<String>(Channel.UNLIMITED).apply {
        responses.forEach { trySend(it) }
    }

    val writtenLines = mutableListOf<String>()

    override val isRunning: Boolean = true
    override val exitCode: Int? = null

    override suspend fun writeLine(line: String) {
        writtenLines += line
    }

    override suspend fun readLine(): String? {
        return channel.receiveCatching().getOrNull()
    }

    override suspend fun stop(): Boolean = true
}
