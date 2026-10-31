package com.aico.mobile.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

private val messageJson = Json { ignoreUnknownKeys = true }

/** Prompt sheet produced by Aico on desktop; Android renders it as plain text. */
@Serializable
data class MessagePromptCard(
    val title: String = "",
    val model: String = "",
    val prompt: String = "",
    val negative: String = "",
    @SerialName("aspect_ratio") val aspectRatio: String = "",
    val resolution: String = "",
    val notes: String = "",
)

fun Message.attachments(): List<Attachment> {
    val value = metadata["attachments"] ?: return emptyList()
    return runCatching {
        messageJson.decodeFromJsonElement<List<Attachment>>(value)
    }.getOrDefault(emptyList())
}

fun Message.promptCards(): List<MessagePromptCard> {
    val value = metadata["promptCards"] ?: return emptyList()
    return runCatching {
        messageJson.decodeFromJsonElement<List<MessagePromptCard>>(value)
    }.getOrDefault(emptyList())
}
