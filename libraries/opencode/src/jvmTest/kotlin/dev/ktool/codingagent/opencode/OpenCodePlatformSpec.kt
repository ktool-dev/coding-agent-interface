package dev.ktool.codingagent.opencode

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class OpenCodePlatformSpec : BddSpec({
    "normalizing a version without a v prefix" {
        Given("a version string without a v prefix")
        val version = "0.0.55"

        When("it is normalized")
        val result = normalizeVersion(version)

        Then("the v prefix is added")
        result shouldBe "v0.0.55"
    }

    "normalizing a version with a v prefix" {
        Given("a version string with a v prefix")
        val version = "v0.0.55"

        When("it is normalized")
        val result = normalizeVersion(version)

        Then("the version is unchanged")
        result shouldBe "v0.0.55"
    }

    "building an asset URL" {
        Given("a version, base URL and platform")
        val version = "0.0.55"
        val baseUrl = "https://example.com/releases"
        val platform = OpenCodePlatform("mac", "arm64")

        When("the asset URL is built")
        val result = assetUrl(version, baseUrl, platform)

        Then("the URL contains the normalized version, OS and architecture")
        result shouldBe "https://example.com/releases/v0.0.55/opencode-mac-arm64.tar.gz"
    }

    "detecting the current platform" {
        Given("the current runtime")

        When("the platform is detected")
        val platform = detectOpenCodePlatform()

        Then("the OS and architecture are supported by OpenCode releases")
        listOf("mac", "linux") shouldContain platform.os
        listOf("x86_64", "arm64") shouldContain platform.arch
    }
})
