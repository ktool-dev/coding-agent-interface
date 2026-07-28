package dev.ktool.codingagent

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe

class AgentResultSpec : BddSpec({
    "creating an agent result" {
        Given("a text response and session id")
        val text = "Done!"
        val sessionId = "session-123"

        When("the result is constructed")
        val result = AgentResult(text, sessionId)

        Then("all properties are set")
        result.text shouldBe text
        result.sessionId shouldBe sessionId
    }
})