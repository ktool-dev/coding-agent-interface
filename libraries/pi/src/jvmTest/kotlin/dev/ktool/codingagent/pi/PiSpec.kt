package dev.ktool.codingagent.pi

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe

class PiSpec : BddSpec({
    "creating a Pi manager" {
        Given("a version and install directory")
        val version = "1.2.3"
        val installDir = "/tmp/pi-test"

        When("the manager is constructed")
        val pi = Pi(version, installDir)

        Then("the version, install directory and npm executable are stored")
        pi.version shouldBe version
        pi.installDir shouldBe installDir
        pi.npmExecutable shouldBe "npm"
    }

    "normalizing a version with a v prefix" {
        Given("a version string with a v prefix")

        When("the manager is constructed")
        val pi = Pi("v1.2.3")

        Then("the version is stored as-is")
        pi.version shouldBe "v1.2.3"
    }
})
