package dev.ktool.codingagent.pi

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe

class PiProcessFactorySpec : BddSpec({
    "starting a process via the default JVM factory" {
        Given("the default process factory")
        val factory = defaultPiProcessFactory()

        When("a simple command is started and read")
        val process = factory.start(listOf("echo", "hello"))
        val line = process.readLine()
        process.stop()

        Then("the output is read from stdout")
        line shouldBe "hello"
        process.exitCode shouldBe 0
    }
})
