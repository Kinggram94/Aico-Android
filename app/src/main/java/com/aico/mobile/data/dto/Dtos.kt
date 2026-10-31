package com.aico.mobile.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable data class PairRequest(val token: String)

@Serializable data class PairResponse(val session: String)

@Serializable
data class StatusResponse(
    val ok: Boolean = false,
    val protocol: Int = 1,
    val version: String = "",
    val capabilities: List<String> = emptyList(),
)

@Serializable data class ComfyState(val state: String = "stopped", val detail: String = "")

@Serializable
data class MediaTargetInfo(
    val nodeId: String = "",
    val inputName: String = "",
    val title: String = "",
    val kind: String = "image",
    val label: String = "",
)

@Serializable
data class ResolutionInfo(
    val multiple: Int = 64,
    val currentWidth: Int? = null,
    val currentHeight: Int? = null,
    val currentRatio: String? = null,
    val currentMegapixels: Double? = null,
)

@Serializable
data class WorkflowInfo(
    val filename: String,
    val name: String,
    val folder: String = "",
    val kind: String = "image",
    val models: List<String> = emptyList(),
    val promptMode: String = "simple",
    val hasNegative: Boolean = false,
    val requiresMedia: Boolean = false,
    val mediaTargets: List<MediaTargetInfo> = emptyList(),
    val supportsResolution: Boolean = false,
    val resolution: ResolutionInfo? = null,
    val outputs: List<String> = emptyList(),
    val runnable: Boolean = false,
    val runNote: String? = null,
)

@Serializable
data class WorkflowListResponse(
    val comfy: ComfyState = ComfyState(),
    val workflows: List<WorkflowInfo> = emptyList(),
)

@Serializable
data class MediaRef(
    val attachmentId: String? = null,
    val assetId: String? = null,
    val slot: String? = null,
)

@Serializable
data class RunRequest(
    val conversationId: String? = null,
    val filename: String,
    val prompt: String = "",
    val negativePrompt: String? = null,
    val aspectRatio: String? = null,
    val megapixels: Double? = null,
    val attachmentIds: List<String> = emptyList(),
    val media: List<MediaRef> = emptyList(),
)

@Serializable
data class RunResponse(
    @SerialName("runId") val runId: String,
    @SerialName("conversationId") val conversationId: String,
)

@Serializable
data class Attachment(
    val id: String,
    val name: String = "",
    val mime: String = "",
    val kind: String = "image",
    val size: Long = 0,
    val width: Int? = null,
    val height: Int? = null,
    val createdAt: Long = 0,
)

@Serializable
data class Conversation(
    val id: String,
    val title: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val messageCount: Long = 0,
    val lastMessage: String = "",
    val lastMessageAt: Long? = null,
)

@Serializable
data class Message(
    val id: String,
    val conversationId: String = "",
    val role: String = "",
    val content: String = "",
    val reasoning: String = "",
    val metadata: JsonObject = JsonObject(emptyMap()),
    val createdAt: Long = 0,
)

@Serializable
data class BranchResponse(
    val conversation: Conversation,
    val prefill: String = "",
)

@Serializable
data class EventsResponse(
    val events: List<JsonObject> = emptyList(),
    val finished: Boolean = false,
    val next: Int = 0,
)

@Serializable
data class SendMessageRequest(
    val content: String,
    val attachmentIds: List<String> = emptyList(),
    val skillIds: List<String> = emptyList(),
)

@Serializable
data class Skill(
    val id: String,
    val name: String = "",
    val baseName: String = "",
    val description: String = "",
    val kind: String = "",
    val model: String = "",
    val tags: List<String> = emptyList(),
    val builtIn: Boolean = false,
    val folder: Boolean = false,
    val category: String = "",
)

@Serializable
data class SendMessageResponse(
    @SerialName("runId") val runId: String,
    @SerialName("conversationId") val conversationId: String,
)

@Serializable data class ApprovalRequest(val approved: Boolean)
