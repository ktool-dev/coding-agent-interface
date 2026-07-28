package dev.ktool.codingagent.pi

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe

class PiPlatformSpec : BddSpec({
    "normalizing a version without a v prefix" {
        Given("a version string without a v prefix")
        val version = "1.2.3"

        When("it is normalized")
        val result = normalizeVersion(version)

        Then("the version is unchanged")
        result shouldBe "1.2.3"
    }

    "normalizing a version with a v prefix" {
        Given("a version string with a v prefix")
        val version = "v1.2.3"

        When("it is normalized")
        val result = normalizeVersion(version)

        Then("the v prefix is removed")
        result shouldBe "1.2.3"
    }

    "building an npm package specifier" {
        Given("a version with a v prefix")
        val version = "v1.2.3"

        When("the npm package specifier is built")
        val result = npmPackage(version)

        Then("it contains the normalized version")
        result shouldBe "@earendil-works/pi-coding-agent@1.2.3"
    }

    "selecting the binary name for windows" {
        Given("a windows platform")
        val platform = PiPlatform("windows", "x86_64")

        When("the binary name is requested")
        val result = platform.binaryName

        Then("it is pi.cmd")
        result shouldBe "pi.cmd"
    }

    "selecting the binary name for non-windows" {
        Given("a linux platform")
        val platform = PiPlatform("linux", "x86_64")

        When("the binary name is requested")
        val result = platform.binaryName

        Then("it is pi")
        result shouldBe "pi"
    }

    "detecting the current platform" {
        Given("the current runtime")

        When("the platform is detected")
        val platform = detectPiPlatform()

        Then("the OS is one of the supported values")
        listOf("mac", "linux", "windows") shouldContain platform.os
    }
})
