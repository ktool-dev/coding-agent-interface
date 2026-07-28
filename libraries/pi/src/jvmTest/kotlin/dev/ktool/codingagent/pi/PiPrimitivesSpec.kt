package dev.ktool.codingagent.pi

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe
import java.io.File
import java.nio.file.Files

class PiPrimitivesSpec : BddSpec({
    "finding an existing Pi binary" {
        Given("a fake installed Pi version")
        val dir = Files.createTempDirectory("pi").toFile()
        val version = "1.2.3"
        val binary = File(dir, "$version/node_modules/.bin/pi")
        binary.parentFile!!.mkdirs()
        binary.writeText("#!/bin/sh\n")

        When("the binary is located")
        val result = findPiBinary(dir.absolutePath, version, PiPlatform("mac", "arm64"))

        Then("the absolute path is returned")
        result shouldBe binary.absolutePath

        // Cleanup
        dir.deleteRecursively()
    }

    "returning an existing installation without running npm" {
        Given("a fake installed Pi version")
        val dir = Files.createTempDirectory("pi").toFile()
        val version = "1.2.3"
        val binary = File(dir, "$version/node_modules/.bin/pi")
        binary.parentFile!!.mkdirs()
        binary.writeText("#!/bin/sh\n")

        When("install is called for the existing version")
        val result = installPi(version, dir.absolutePath, "npm")

        Then("the existing installation is returned")
        result.version shouldBe version
        result.binaryPath shouldBe binary.absolutePath

        // Cleanup
        dir.deleteRecursively()
    }
})
