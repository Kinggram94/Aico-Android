package com.aico.mobile.ui.redesign

import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.Conversation
import com.aico.mobile.data.dto.Message

data class AicoToolTrace(
    val id: String,
    val name: String,
    val label: String,
    val detail: String,
    val finished: Boolean = false,
    val ok: Boolean = true,
    val durationMs: Long = 0L,
)

data class AicoChatUiState(
    val conversationId: String? = null,
    val conversationTitle: String = "",
    val messages: List<Message> = emptyList(),
    val streaming: String = "",
    val reasoning: String = "",
    val tools: List<AicoToolTrace> = emptyList(),
    val artifacts: List<Attachment> = emptyList(),
    val runId: String? = null,
    val approvals: Map<String, RunEvent.ApprovalRequested> = emptyMap(),
    val error: String? = null,
    val refreshTick: Long = 0L,
) {
    val busy: Boolean get() = runId != null

    fun reduce(event: RunEvent): AicoChatUiState = when (event) {
        is RunEvent.Started -> this
        is RunEvent.Delta -> if (runId == null) this else copy(streaming = streaming + event.content)
        is RunEvent.ReasoningDelta -> if (runId == null) this else copy(reasoning = reasoning + event.content)
        is RunEvent.ToolStarted -> if (runId == null) {
            this
        } else {
            copy(
                tools = tools.filterNot { it.id == event.id } + AicoToolTrace(
                    id = event.id,
                    name = event.name,
                    label = event.label.ifBlank { event.name },
                    detail = event.detail,
                ),
            )
        }
        is RunEvent.ToolFinished -> if (runId == null) {
            this
        } else {
            copy(
                tools = tools.map { trace ->
                    if (trace.id == event.id) {
                        trace.copy(
                            finished = true,
                            ok = event.ok,
                            detail = event.detail.ifBlank { trace.detail },
                            durationMs = event.durationMs,
                        )
                    } else {
                        trace
                    }
                },
            )
        }
        is RunEvent.Artifact -> copy(artifacts = artifacts + event.attachments)
        is RunEvent.ApprovalRequested -> copy(approvals = approvals + (event.id to event))
        is RunEvent.ApprovalResolved -> copy(approvals = approvals - event.id)
        is RunEvent.Done -> copy(
            conversationTitle = event.conversation.title,
            messages = messages + event.assistant,
            streaming = "",
            reasoning = "",
            tools = emptyList(),
            runId = null,
            approvals = emptyMap(),
            error = null,
            refreshTick = refreshTick + 1,
        )
        is RunEvent.Error -> copy(
            error = event.message.ifBlank { "回复失败" },
            streaming = "",
            reasoning = "",
            tools = emptyList(),
            runId = null,
            approvals = emptyMap(),
            refreshTick = refreshTick + 1,
        )
        is RunEvent.Cancelled -> copy(
            streaming = "",
            reasoning = "",
            tools = emptyList(),
            runId = null,
            approvals = emptyMap(),
            refreshTick = refreshTick + 1,
        )
        is RunEvent.TitleUpdated -> copy(conversationTitle = event.title)
        else -> this
    }
}
