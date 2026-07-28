@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package dev.ktool.codingagent.pi.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Shared JSON configuration for Pi RPC messages.
 */
internal val piJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

/**
 * Prompt command sent to Pi's RPC mode.
 */
@Serializable
internal data class PromptCommand(
    @EncodeDefault
    val type: String = "prompt",
    val message: String,
)

/**
 * State query command sent to Pi's RPC mode.
 */
@Serializable
internal data class GetStateCommand(
    @EncodeDefault
    val type: String = "get_state",
)

/**
 * Returns the `type` field of a JSONL record, or an empty string if it is missing.
 */
internal fun JsonObject.type(): String =
    this["type"]?.jsonPrimitive?.content ?: ""

/**
 * Returns `true` if this record is a successful response to [command].
 */
internal fun JsonObject.isResponse(command: String): Boolean =
    type() == "response" && this["command"]?.jsonPrimitive?.content == command

/**
 * Returns the text delta from a `message_update` event, if any.
 */
internal fun JsonObject.textDelta(): String? =
    this["assistantMessageEvent"]
        ?.jsonObject
        ?.get("delta")
        ?.jsonPrimitive
        ?.content

/**
 * Returns the `sessionId` from a `get_state` response, if present.
 */
internal fun JsonObject.sessionId(): String? =
    this["data"]
        ?.jsonObject
        ?.get("sessionId")
        ?.jsonPrimitive
        ?.content

/**
 * Returns the `text` from a `get_last_assistant_text` response, if present.
 */
internal fun JsonObject.lastAssistantText(): String? =
    this["data"]
        ?.jsonObject
        ?.get("text")
        ?.jsonPrimitive
        ?.content

/**
 * Returns `true` if this record is a response with `success: false`.
 *
 * Accepts both JSON booleans and the string `"false"` for maximum compatibility.
 */
internal fun JsonObject.isErrorResponse(): Boolean {
    if (type() != "response") return false
    val success = this["success"]?.jsonPrimitive ?: return false
    return success.content.toBooleanStrictOrNull() == false
}

/**
 * Returns the error message from a failed response, if present.
 */
internal fun JsonObject.errorMessage(): String? =
    this["error"]?.jsonPrimitive?.content

/**
 * Parses a JSONL string into a [JsonObject].
 */
internal fun parseJsonObject(line: String): JsonObject =
    piJson.decodeFromString(JsonObject.serializer(), line)
