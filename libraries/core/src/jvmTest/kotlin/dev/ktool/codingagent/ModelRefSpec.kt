package dev.ktool.codingagent

import dev.ktool.kotest.BddSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

class ModelRefSpec : BddSpec({
    "parsing a valid model reference" {
        Given("a model string in provider/model format")
        val value = "openai/gpt-4o"

        When("it is parsed")
        val result = ModelRef.parse(value)

        Then("the provider and model are separated correctly")
        result.provider shouldBe "openai"
        result.model shouldBe "gpt-4o"
    }

    "parsing an invalid model reference" {
        Given("a model string without a slash")
        val value = "gpt-4o"

        When("it is parsed")
        val exception = shouldThrow<IllegalArgumentException> {
            ModelRef.parse(value)
        }

        Then("parsing throws an IllegalArgumentException")
        exception.message shouldContain "provider/model"
    }

    "creating a model reference directly" {
        Given("a provider and model")
        val provider = "anthropic"
        val model = "claude-3-5-sonnet"

        When("the model reference is constructed")
        val result = ModelRef(provider, model)

        Then("the properties are stored")
        result.provider shouldBe provider
        result.model shouldBe model
    }
})

