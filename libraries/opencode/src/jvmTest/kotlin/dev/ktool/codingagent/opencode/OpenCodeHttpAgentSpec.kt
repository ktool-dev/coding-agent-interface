package dev.ktool.codingagent.opencode

import dev.ktool.kotest.BddSpec
import dev.ktool.codingagent.AgentEvent
import dev.ktool.codingagent.AgentRequest
import dev.ktool.codingagent.AgentResult
import dev.ktool.codingagent.ApiKeyLlmCredentials
import dev.ktool.codingagent.BearerTokenLlmCredentials
import dev.ktool.codingagent.ModelRef
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.toList

class OpenCodeHttpAgentSpec : BddSpec({
    "creating a new session and sending a message" {
        Given("a mock OpenCode server that returns a session and text response")
        val sessionId = "session-abc"
        val responseText = "Hello, world!"
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"$sessionId"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/$sessionId/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"$responseText"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("a request is executed")
        val result = agent.execute(AgentRequest(prompt = "Say hello"))

        Then("a new session is created and the text response is returned")
        result.text shouldBe responseText
        result.sessionId shouldBe sessionId
    }

    "reusing an existing session" {
        Given("a mock OpenCode server and an existing session id")
        val sessionId = "session-existing"
        val responseText = "Continuing..."
        var sessionEndpointCalled = false
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> {
                    sessionEndpointCalled = true
                    respond("", HttpStatusCode.BadRequest)
                }
                "/session/$sessionId/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"$responseText"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("a request with an existing session id is executed")
        val result = agent.execute(
            AgentRequest(
                prompt = "Continue",
                sessionId = sessionId,
            )
        )

        Then("the session endpoint is not called and the response uses the existing session")
        sessionEndpointCalled shouldBe false
        result.text shouldBe responseText
        result.sessionId shouldBe sessionId
    }

    "sending a model override" {
        Given("a request with a model reference")
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"session-model"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/session-model/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"ok"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("a request with a model is executed")
        val result = agent.execute(
            AgentRequest(
                prompt = "Use a specific model",
                model = ModelRef("anthropic", "claude-3-5-sonnet"),
            )
        )

        Then("the result is returned successfully")
        result.text shouldBe "ok"
    }

    "ignoring non-text response parts" {
        Given("a mock server returning text and tool parts")
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"session-parts"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/session-parts/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"first"},{"type":"tool","toolCallId":"1","name":"ls"},{"type":"text","text":"second"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("a request is executed")
        val result = agent.execute(AgentRequest(prompt = "List files"))

        Then("only text parts are joined into the response")
        result.text shouldBe "first\nsecond"
    }

    "sending API key credentials in the authorization header" {
        Given("an agent configured with API key credentials")
        val apiKey = "sk-secret"
        val capturedHeaders = mutableListOf<String?>()
        val mockEngine = MockEngine { request ->
            capturedHeaders.add(request.headers["Authorization"])
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"session-creds"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/session-creds/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"authenticated"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(
            client = client,
            credentials = ApiKeyLlmCredentials("openai", apiKey),
        )

        When("a request is executed")
        val result = agent.execute(AgentRequest(prompt = "Secure task"))

        Then("the credentials are sent as a bearer authorization header on both calls")
        capturedHeaders shouldNotBe emptyList<String?>()
        capturedHeaders.forEach { it shouldBe "Bearer $apiKey" }
        result.text shouldBe "authenticated"
    }

    "overriding default credentials with request credentials" {
        Given("default credentials and request credentials")
        val defaultKey = "sk-default"
        val requestToken = "token-request"
        val capturedHeaders = mutableListOf<String?>()
        val mockEngine = MockEngine { request ->
            capturedHeaders.add(request.headers["Authorization"])
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"session-override"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/session-override/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"overridden"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(
            client = client,
            credentials = ApiKeyLlmCredentials("openai", defaultKey),
        )

        When("a request with its own credentials is executed")
        val result = agent.execute(
            AgentRequest(
                prompt = "Override",
                credentials = BearerTokenLlmCredentials("anthropic", requestToken),
            )
        )

        Then("the request credentials are used")
        capturedHeaders.forEach { it shouldBe "Bearer $requestToken" }
        result.text shouldBe "overridden"
    }

    "not sending authorization header when credentials are absent" {
        Given("a mock server and no credentials")
        val capturedHeaders = mutableListOf<String?>()
        val mockEngine = MockEngine { request ->
            capturedHeaders.add(request.headers["Authorization"])
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"session-noauth"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/session-noauth/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"no auth"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("a request is executed")
        val result = agent.execute(AgentRequest(prompt = "No auth"))

        Then("no authorization header is sent")
        capturedHeaders.forEach { it shouldBe null }
        result.text shouldBe "no auth"
    }

    "streaming emits text delta and finished events" {
        Given("a mock server and a streaming request")
        val sessionId = "session-stream"
        val responseText = "Hello, world!"
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"$sessionId"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/$sessionId/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"$responseText"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("executeStream is collected with streaming enabled")
        val events = agent.executeStream(
            AgentRequest(prompt = "Say hello", streaming = true)
        ).toList()

        Then("a text delta followed by a finished event is emitted")
        events shouldBe listOf(
            AgentEvent.TextDelta(responseText),
            AgentEvent.Finished(AgentResult(responseText, sessionId)),
        )
    }

    "non-streaming executeStream emits only finished event" {
        Given("a mock server and a non-streaming request")
        val sessionId = "session-nostream"
        val responseText = "Hello!"
        val mockEngine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/session" -> respond(
                    content = """{"id":"$sessionId"}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                "/session/$sessionId/message" -> respond(
                    content = """{"parts":[{"type":"text","text":"$responseText"}]}""",
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, "application/json"),
                )
                else -> respond("Not Found", HttpStatusCode.NotFound)
            }
        }
        val client = HttpClient(mockEngine) {
            install(ContentNegotiation) { json(defaultJson()) }
        }
        val agent = OpenCodeHttpAgent(client = client)

        When("executeStream is collected with streaming disabled")
        val events = agent.executeStream(AgentRequest(prompt = "Say hello")).toList()

        Then("only a finished event is emitted")
        events shouldBe listOf(
            AgentEvent.Finished(AgentResult(responseText, sessionId)),
        )
    }
})
