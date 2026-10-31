package com.aico.mobile.ui.redesign

import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.dto.Message
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AicoChatStateTest {
    private fun message(id: String, content: String = "") = Message(
        id = id,
        conversationId = "c1",
        role = "assistant",
        content = content,
    )

    @Test
    fun `delta accumulates only while a run is active`() {
        val idle = AicoChatUiState(runId = null).reduce(RunEvent.Delta("你好"))
        val active = idle.copy(runId = "r1").reduce(RunEvent.Delta("你好"))
        val accumulated = active.reduce(RunEvent.Delta("！"))

        assertEquals("", idle.streaming)
        assertEquals("你好", active.streaming)
        assertEquals("你好！", accumulated.streaming)
    }

    @Test
    fun `reasoning and tools accumulate while a run is active`() {
        val state = AicoChatUiState(runId = "r1")
            .reduce(RunEvent.ReasoningDelta("先想"))
            .reduce(RunEvent.ToolStarted("t1", "comfy.run", "生成图片", "workflow"))
            .reduce(RunEvent.ToolFinished("t1", true, "完成", 1200L))

        assertEquals("先想", state.reasoning)
        assertEquals(1, state.tools.size)
        assertTrue(state.tools.single().finished)
        assertEquals(1200L, state.tools.single().durationMs)
    }

    @Test
    fun `approvals are added and resolved by id`() {
        val requested = AicoChatUiState()
            .reduce(RunEvent.ApprovalRequested("a1", "comfy.run", "执行"))
        val resolved = requested.reduce(RunEvent.ApprovalResolved("a1", true))

        assertTrue("a1" in requested.approvals)
        assertFalse("a1" in resolved.approvals)
    }

    @Test
    fun `artifact exposes generated attachments`() {
        val state = AicoChatUiState().reduce(
            RunEvent.Artifact(
                listOf(com.aico.mobile.data.dto.Attachment(id = "img1", kind = "image")),
            ),
        )

        assertEquals("img1", state.artifacts.single().id)
    }

    @Test
    fun `done reconciles and ends the run`() {
        val state = AicoChatUiState(
            runId = "r1",
            streaming = "partial",
            reasoning = "old",
            tools = listOf(AicoToolTrace("t1", "工具", "生成", "detail", finished = true, durationMs = 1L)),
            approvals = mapOf("a1" to RunEvent.ApprovalRequested("a1", "tool", "detail")),
        ).reduce(
            RunEvent.Done(
                assistant = message("m2", "完成"),
                conversation = com.aico.mobile.data.dto.Conversation(id = "c1", title = "新会话"),
            ),
        )

        assertNull(state.runId)
        assertEquals("", state.streaming)
        assertEquals("", state.reasoning)
        assertTrue(state.tools.isEmpty())
        assertTrue(state.approvals.isEmpty())
        assertEquals("m2", state.messages.single().id)
        assertEquals("新会话", state.conversationTitle)
        assertEquals(1, state.refreshTick)
    }

    @Test
    fun `error and cancelled end the run without losing messages`() {
        val base = AicoChatUiState(messages = listOf(message("m1", "原内容")), runId = "r1")
        val errorState = base.reduce(RunEvent.Error("失败", null))
        val cancelled = base.reduce(RunEvent.Cancelled(null))

        assertEquals("失败", errorState.error)
        assertNull(errorState.runId)
        assertNull(cancelled.runId)
        assertEquals(listOf("m1"), cancelled.messages.map { it.id })
        assertTrue(cancelled.refreshTick > 0)
    }
}
