package dev.ktool.codingagent.opencode

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class OpenCodeSpec : BddSpec({
    "creating an OpenCode manager" {
        Given("a version and install directory")
        val version = "0.0.55"
        val installDir = "/tmp/opencode-test"

        When("the manager is constructed")
        val openCode = OpenCode(version, installDir)

        Then("the version and install directory are stored")
        openCode.version shouldBe version
        openCode.installDir shouldBe installDir
        openCode.baseUrl shouldContain "opencode-ai"
    }
})
