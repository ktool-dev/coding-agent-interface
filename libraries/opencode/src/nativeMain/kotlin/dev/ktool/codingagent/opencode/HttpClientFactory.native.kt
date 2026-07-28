package dev.ktool.codingagent.opencode

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO

internal actual fun defaultHttpClient(): HttpClient = HttpClient(CIO).configureContentNegotiation()
