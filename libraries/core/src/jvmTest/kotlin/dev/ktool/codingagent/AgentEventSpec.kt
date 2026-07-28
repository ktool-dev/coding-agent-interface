package dev.ktool.codingagent

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList

class AgentEventSpec : BddSpec({
    "text delta event stores delta" {
        Given("a text delta")
        val delta = "hello"

        When("the event is created")
        val event = AgentEvent.TextDelta(delta)

        Then("the delta is stored")
        event.delta shouldBe delta
    }

    "tool call started event stores fields" {
        Given("tool call data")
        val id = "call-1"
        val name = "read_file"
        val arguments = "{}"

        When("the event is created")
        val event = AgentEvent.ToolCallStarted(id, name, arguments)

        Then("all fields are stored")
        event.id shouldBe id
        event.name shouldBe name
        event.arguments shouldBe arguments
    }

    "tool call finished event stores fields" {
        Given("tool call data")
        val id = "call-1"
        val result = "file contents"

        When("the event is created")
        val event = AgentEvent.ToolCallFinished(id, result)

        Then("all fields are stored")
        event.id shouldBe id
        event.result shouldBe result
    }

    "reasoning delta event stores delta" {
        Given("a reasoning delta")
        val delta = "thinking..."

        When("the event is created")
        val event = AgentEvent.ReasoningDelta(delta)

        Then("the delta is stored")
        event.delta shouldBe delta
    }

    "status event stores message" {
        Given("a status message")
        val message = "working..."

        When("the event is created")
        val event = AgentEvent.Status(message)

        Then("the message is stored")
        event.message shouldBe message
    }

    "finished event stores result" {
        Given("a result")
        val result = AgentResult("done", "session-1")

        When("the event is created")
        val event = AgentEvent.Finished(result)

        Then("the result is stored")
        event.result shouldBe result
    }
})

class CodingAgentSpec : BddSpec({

    "default executeStream emits finished with execute result" {
        Given("an agent with a default executeStream implementation")
        val result = AgentResult("hello", "session-1")
        val agent = object : CodingAgent {
            override suspend fun execute(request: AgentRequest): AgentResult = result
        }

        When("executeStream is collected")
        val events = agent.executeStream(AgentRequest("hi")).toList()

        Then("a single finished event is emitted")
        events shouldBe listOf(AgentEvent.Finished(result))
    }

    "toAgentResult collects text deltas and finished result" {
        Given("a stream with text deltas and a finished event")
        val stream = flowOf(
            AgentEvent.TextDelta("Hello, "),
            AgentEvent.TextDelta("world!"),
            AgentEvent.Finished(AgentResult("ignored", "session-1")),
        )

        When("the stream is collected to a result")
        val result = stream.toAgentResult()

        Then("the finished result is returned")
        result shouldBe AgentResult("ignored", "session-1")
    }

    "toAgentResult returns collected text when no finished event is emitted" {
        Given("a stream with only text deltas")
        val stream = flowOf(
            AgentEvent.TextDelta("Hello, "),
            AgentEvent.TextDelta("world!"),
        )

        When("the stream is collected to a result")
        val result = stream.toAgentResult()

        Then("the concatenated text is returned with an empty session id")
        result shouldBe AgentResult("Hello, world!", "")
    }
})
