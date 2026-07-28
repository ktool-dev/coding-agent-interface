package dev.ktool.codingagent.opencode

import dev.ktool.codingagent.AgentEvent
import dev.ktool.codingagent.AgentRequest
import dev.ktool.codingagent.AgentResult
import dev.ktool.codingagent.ApiKeyLlmCredentials
import dev.ktool.codingagent.BearerTokenLlmCredentials
import dev.ktool.codingagent.CodingAgent
import dev.ktool.codingagent.LlmCredentials
import dev.ktool.codingagent.ModelRef
import dev.ktool.codingagent.opencode.dto.*
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/**
 * HTTP implementation of [CodingAgent] that talks to a running OpenCode server.
 *
 * The agent implements [AutoCloseable] so it can close the underlying Ktor client
 * when it is no longer needed. If you pass your own [HttpClient], it will be closed
 * along with the agent, so the client should be dedicated to this agent.
 *
 * @property baseUrl Base URL of the OpenCode HTTP server, defaults to `http://127.0.0.1:4096`.
 * @property client Ktor [HttpClient] used to perform requests. Defaults to a client configured with JSON content negotiation.
 * @property credentials Optional default credentials used to authenticate with the LLM provider.
 *   Request-level credentials take precedence over these defaults.
 */
class OpenCodeHttpAgent(
    baseUrl: String = DEFAULT_BASE_URL,
    private val client: HttpClient = defaultHttpClient(),
    private val credentials: LlmCredentials? = null,
) : CodingAgent, AutoCloseable {

    private val baseUrl = baseUrl.trimEnd('/')

    override suspend fun execute(request: AgentRequest): AgentResult {
        val effectiveCredentials = request.credentials ?: credentials
        val sessionId = request.sessionId
        val session = if (sessionId == null) {
            client.post("$baseUrl/session") {
                contentType(ContentType.Application.Json)
                applyCredentials(effectiveCredentials)
                setBody(CreateSessionRequest(title = request.prompt.take(TITLE_LENGTH_LIMIT)))
            }.body<SessionResponse>()
        } else {
            SessionResponse(id = sessionId)
        }

        val response = client.post("$baseUrl/session/${session.id}/message") {
            contentType(ContentType.Application.Json)
            applyCredentials(effectiveCredentials)
            setBody(
                SendMessageRequest(
                    model = request.model?.toApiModel(),
                    parts = listOf(TextPart(text = request.prompt)),
                )
            )
        }.body<MessageResponse>()

        return AgentResult(
            text = response.parts
                .filter { it.type == "text" }
                .mapNotNull { it.text }
                .joinToString("\n"),
            sessionId = session.id,
        )
    }

    override fun executeStream(request: AgentRequest): Flow<AgentEvent> = flow {
        val result = execute(request)
        if (request.streaming) {
            emit(AgentEvent.TextDelta(result.text))
        }
        emit(AgentEvent.Finished(result))
    }

    override fun close() {
        client.close()
    }

    private fun ModelRef.toApiModel(): ModelSelection = ModelSelection(
        providerID = provider,
        modelID = model,
    )

    private fun HttpRequestBuilder.applyCredentials(credentials: LlmCredentials?) {
        when (credentials) {
            is ApiKeyLlmCredentials -> header("Authorization", "Bearer ${credentials.key}")
            is BearerTokenLlmCredentials -> header("Authorization", "Bearer ${credentials.token}")
            null -> Unit
        }
    }

    companion object {
        const val DEFAULT_BASE_URL: String = "http://127.0.0.1:4096"
        internal const val TITLE_LENGTH_LIMIT: Int = 80
    }
}
