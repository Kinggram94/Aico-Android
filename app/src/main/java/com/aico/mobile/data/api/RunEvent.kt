package com.aico.mobile.data.api

import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.Conversation
import com.aico.mobile.data.dto.Message
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

sealed interface RunEvent {
    data class Started(
        val runId: String,
        val userMessageId: String,
        val assistantMessageId: String,
    ) : RunEvent
    data class Status(val message: String) : RunEvent
    data class Generation(
        val phase: String,
        val promptId: String?,
        val elapsedMs: Long?,
        val queuePosition: Int?,
    ) : RunEvent
    data class Artifact(val attachments: List<Attachment>) : RunEvent
    data class Delta(val content: String) : RunEvent
    data class ReasoningDelta(val content: String) : RunEvent
    data class ToolStarted(
        val id: String,
        val name: String,
        val label: String,
        val detail: String,
    ) : RunEvent
    data class ToolFinished(
        val id: String,
        val ok: Boolean,
        val detail: String,
        val durationMs: Long,
    ) : RunEvent
    data class Usage(
        val promptTokens: Int,
        val completionTokens: Int,
        val totalTokens: Int,
        val cachedTokens: Int,
        val contextTokens: Int,
    ) : RunEvent
    data class Todo(val content: String, val status: String)
    data class TodoUpdated(val todos: List<Todo>) : RunEvent
    data class TitleUpdated(val title: String) : RunEvent
    data class ApprovalRequested(val id: String, val tool: String, val detail: String) : RunEvent
    data class ApprovalResolved(val id: String, val approved: Boolean) : RunEvent
    data class Done(val assistant: Message, val conversation: Conversation) : RunEvent
    data class Error(val message: String, val assistant: Message?) : RunEvent
    data class Cancelled(val assistant: Message?) : RunEvent
    data object Finished : RunEvent
}

object RunEventParser {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun parse(element: JsonObject): RunEvent? {
        return when (element["type"]?.jsonPrimitive?.contentOrNull) {
            "started" -> {
                val user = element.objectOrNull("userMessage")
                val assistant = element.objectOrNull("assistantMessage")
                if (user == null || assistant == null) {
                    null
                } else {
                    RunEvent.Started(
                        runId = element["runId"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        userMessageId = user["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        assistantMessageId = assistant["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    )
                }
            }
            "status" -> RunEvent.Status(element["message"]?.jsonPrimitive?.contentOrNull.orEmpty())
            "delta" -> RunEvent.Delta(element["content"]?.jsonPrimitive?.contentOrNull.orEmpty())
            "reasoningDelta" -> RunEvent.ReasoningDelta(
                element["content"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "generation" -> RunEvent.Generation(
                phase = element["phase"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                promptId = element["promptId"]?.jsonPrimitive?.contentOrNull,
                elapsedMs = element["elapsedMs"]?.jsonPrimitive?.longOrNull,
                queuePosition = element["queuePosition"]?.jsonPrimitive?.intOrNull,
            )
            "toolStarted" -> RunEvent.ToolStarted(
                id = element["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                name = element["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                label = element["label"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                detail = element["detail"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "toolFinished" -> RunEvent.ToolFinished(
                id = element["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                ok = element["ok"]?.jsonPrimitive?.booleanOrNull ?: false,
                detail = element["detail"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                durationMs = element["durationMs"]?.jsonPrimitive?.longOrNull ?: 0L,
            )
            "usage" -> element.objectOrNull("usage")?.let { usage ->
                fun int(key: String) = usage[key]?.jsonPrimitive?.intOrNull ?: 0
                RunEvent.Usage(
                    promptTokens = int("promptTokens"),
                    completionTokens = int("completionTokens"),
                    totalTokens = int("totalTokens"),
                    cachedTokens = int("cachedTokens"),
                    contextTokens = int("contextTokens"),
                )
            }
            "todoUpdated" -> (element["todos"] as? JsonArray)?.let { raw ->
                RunEvent.TodoUpdated(
                    raw.mapNotNull { item ->
                        val content = item.jsonObject["content"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                        RunEvent.Todo(
                            content = content,
                            status = item.jsonObject["status"]?.jsonPrimitive?.contentOrNull ?: "pending",
                        )
                    },
                )
            }
            "titleUpdated" -> RunEvent.TitleUpdated(
                element["title"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "artifact" -> (element["attachments"] as? JsonArray)?.let {
                RunEvent.Artifact(json.decodeFromJsonElement<List<Attachment>>(it))
            }
            "approvalRequested" -> RunEvent.ApprovalRequested(
                id = element["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                tool = element["tool"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                detail = element["detail"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            )
            "approvalResolved" -> RunEvent.ApprovalResolved(
                id = element["id"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                approved = element["approved"]?.jsonPrimitive?.booleanOrNull ?: false,
            )
            "done" -> {
                val assistant = element.objectOrNull("assistantMessage") ?: return null
                val conversation = element.objectOrNull("conversation") ?: return null
                RunEvent.Done(
                    json.decodeFromJsonElement(Message.serializer(), assistant),
                    json.decodeFromJsonElement(Conversation.serializer(), conversation),
                )
            }
            "error" -> RunEvent.Error(
                message = element["message"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                assistant = element.objectOrNull("assistantMessage")?.let {
                    json.decodeFromJsonElement(Message.serializer(), it)
                },
            )
            "cancelled" -> RunEvent.Cancelled(
                element.objectOrNull("assistantMessage")?.let {
                    json.decodeFromJsonElement(Message.serializer(), it)
                }
            )
            else -> null
        }
    }

    private fun JsonObject.objectOrNull(key: String): JsonObject? = this[key] as? JsonObject
}
