package dev.ktool.codingagent.opencode.dto

import kotlinx.serialization.Serializable

@Serializable
internal data class CreateSessionRequest(
    val title: String? = null,
)

@Serializable
internal data class SessionResponse(
    val id: String,
)
