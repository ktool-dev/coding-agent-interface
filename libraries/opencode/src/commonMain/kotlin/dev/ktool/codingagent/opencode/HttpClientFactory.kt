package dev.ktool.codingagent.opencode

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Returns a platform-specific [HttpClient] configured for the OpenCode API.
 */
internal expect fun defaultHttpClient(): HttpClient

internal fun defaultJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

internal fun HttpClient.configureContentNegotiation(): HttpClient = config {
    install(ContentNegotiation) {
        json(defaultJson())
    }
}
