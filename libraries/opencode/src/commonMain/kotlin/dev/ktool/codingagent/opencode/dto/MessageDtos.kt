package dev.ktool.codingagent.opencode.dto

import kotlinx.serialization.Serializable

/**
 * A text part sent to the OpenCode API.
 */
@Serializable
internal data class TextPart(
    val type: String = "text",
    val text: String,
)

/**
 * Model selection sent to the OpenCode API.
 */
@Serializable
internal data class ModelSelection(
    val providerID: String,
    val modelID: String,
)

@Serializable
internal data class SendMessageRequest(
    val model: ModelSelection? = null,
    val parts: List<TextPart>,
)

/**
 * A single part of a message received from the OpenCode API.
 */
@Serializable
internal data class ResponsePart(
    val type: String,
    val text: String? = null,
)

@Serializable
internal data class MessageResponse(
    val parts: List<ResponsePart> = emptyList(),
)
