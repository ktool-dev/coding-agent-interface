package dev.ktool.codingagent

import dev.ktool.kotest.BddSpec
import io.kotest.matchers.shouldBe

class LlmCredentialsSpec : BddSpec({
    "creating API key credentials" {
        Given("a provider and key")
        val provider = "openai"
        val key = "sk-secret"

        When("API key credentials are constructed")
        val credentials = ApiKeyLlmCredentials(provider, key)

        Then("provider and key are set")
        credentials.provider shouldBe provider
        credentials.key shouldBe key
    }

    "creating bearer token credentials" {
        Given("a provider and token")
        val provider = "anthropic"
        val token = "token-secret"

        When("bearer token credentials are constructed")
        val credentials = BearerTokenLlmCredentials(provider, token)

        Then("provider and token are set")
        credentials.provider shouldBe provider
        credentials.token shouldBe token
    }

    "credentials equality" {
        Given("two equal API key credentials")

        When("they are compared")
        val first = ApiKeyLlmCredentials("openai", "sk-secret")
        val second = ApiKeyLlmCredentials("openai", "sk-secret")

        Then("they are equal")
        first shouldBe second
    }
})
