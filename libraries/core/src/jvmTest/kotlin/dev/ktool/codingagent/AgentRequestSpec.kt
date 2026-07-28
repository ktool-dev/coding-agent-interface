package dev.ktool.codingagent

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonPrimitive

class AgentRequestSpec : BddSpec({
    "creating an agent request" {
        Given("a prompt and optional parameters")
        val prompt = "Refactor this class"
        val sessionId = "session-123"
        val model = ModelRef("openai", "gpt-4o")
        val credentials = ApiKeyLlmCredentials("openai", "sk-secret")
        val streaming = true
        val parameters = mapOf("temperature" to JsonPrimitive(0.5))

        When("the request is constructed")
        val request = AgentRequest(
            prompt = prompt,
            sessionId = sessionId,
            model = model,
            credentials = credentials,
            streaming = streaming,
            parameters = parameters,
        )

        Then("all properties are set")
        request.prompt shouldBe prompt
        request.sessionId shouldBe sessionId
        request.model shouldBe model
        request.credentials shouldBe credentials
        request.streaming shouldBe streaming
        request.parameters shouldBe parameters
    }

    "agent request defaults" {
        Given("only a prompt")

        When("the request is constructed with defaults")
        val request = AgentRequest(prompt = "Hello")

        Then("optional properties are null or false")
        request.sessionId shouldBe null
        request.model shouldBe null
        request.credentials shouldBe null
        request.streaming shouldBe false
        request.parameters shouldBe null
    }
})
