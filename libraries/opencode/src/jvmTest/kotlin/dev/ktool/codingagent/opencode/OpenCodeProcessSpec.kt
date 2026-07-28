package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.defaultTextAgentProcessFactory
import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay

class OpenCodeProcessSpec : BddSpec({
    "starting a process that exits immediately" {
        Given("a command that prints and exits")

        When("the process is started")
        val process = startProcess("echo", listOf("hello"))

        Then("it is no longer running and has exit code zero")
        process.isRunning shouldBe false
        process.exitCode shouldBe 0
    }

    "passing environment variables to a process" {
        Given("a command that prints an environment variable")

        When("the process is started with an environment variable")
        val process = defaultTextAgentProcessFactory().start(
            command = listOf("printenv", "TEST_VAR"),
            environment = mapOf("TEST_VAR" to "secret-value"),
        )

        Then("the process sees the environment variable")
        process.readLine() shouldBe "secret-value"
        process.readLine() shouldBe null
        process.exitCode shouldBe 0
    }

    "passing environment variables through startProcess" {
        Given("a command that prints an environment variable")

        When("startProcess is called with an environment variable")
        val process = startProcess(
            binaryPath = "printenv",
            args = listOf("OPENCODE_TEST_VAR"),
            environment = mapOf("OPENCODE_TEST_VAR" to "opencode-secret"),
        )

        Then("the process sees the environment variable")
        var attempts = 0
        while (process.isRunning && attempts < 100) {
            delay(10)
            attempts++
        }
        process.exitCode shouldBe 0
    }
})
