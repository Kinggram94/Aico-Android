package com.aico.mobile

import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.api.RunEventParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunEventTest {
    private fun parse(raw: String) = RunEventParser.parse(Json.parseToJsonElement(raw).jsonObject)

    @Test
    fun parses_generation_event() {
        val event = parse("""{"type":"generation","phase":"queued","promptId":"p1","elapsedMs":0,"queuePosition":2}""")
        assertEquals(RunEvent.Generation("queued", "p1", 0L, 2), event)
    }

    @Test
    fun parses_status_and_delta() {
        assertEquals(
            RunEvent.Status("connected"),
            parse("""{"type":"status","message":"connected"}"""),
        )
        assertEquals(
            RunEvent.Delta("hello"),
            parse("""{"type":"delta","content":"hello"}"""),
        )
    }

    @Test
    fun parses_approval_events() {
        assertEquals(
            RunEvent.ApprovalRequested("a1", "comfy.run", "run workflow"),
            parse("""{"type":"approvalRequested","id":"a1","tool":"comfy.run","detail":"run workflow"}"""),
        )
        assertEquals(
            RunEvent.ApprovalResolved("a1", true),
            parse("""{"type":"approvalResolved","id":"a1","approved":true}"""),
        )
        assertEquals(
            RunEvent.ApprovalResolved("a1", false),
            parse("""{"type":"approvalResolved","id":"a1","approved":false}"""),
        )
    }

    @Test
    fun parses_artifact_and_done() {
        val artifact = parse("""{"type":"artifact","attachments":[{"id":"a1","name":"x.png","mime":"image/png","kind":"image","size":12}]}""")
        assertTrue(artifact is RunEvent.Artifact)
        assertEquals("a1", (artifact as RunEvent.Artifact).attachments[0].id)

        val done = parse("""{"type":"done","assistantMessage":{"id":"m1","conversationId":"c1","role":"assistant","content":"ok","metadata":{}},"conversation":{"id":"c1","title":"t"}}""")
        assertTrue(done is RunEvent.Done)
        assertEquals("ok", (done as RunEvent.Done).assistant.content)
    }

    @Test
    fun ignores_unknown_event() {
        assertEquals(null, parse("""{"type":"totallyUnknown","id":"1"}"""))
    }

    @Test
    fun parses_started_reasoning_and_tools() {
        val base = """{"id":"m1","conversationId":"c1","role":"assistant","content":"","metadata":{}}"""
        assertEquals(
            RunEvent.Started("r1", "u1", "m1"),
            parse("""{"type":"started","runId":"r1","userMessage":{"id":"u1","conversationId":"c1","role":"user","content":"hi","metadata":{}},"assistantMessage":$base}"""),
        )
        assertEquals(
            RunEvent.ReasoningDelta("thinking"),
            parse("""{"type":"reasoningDelta","content":"thinking"}"""),
        )
        assertEquals(
            RunEvent.ToolStarted("t1", "comfy.run", "运行工作流", "star"),
            parse("""{"type":"toolStarted","id":"t1","name":"comfy.run","label":"运行工作流","detail":"star"}"""),
        )
        assertEquals(
            RunEvent.ToolFinished("t1", true, "完成", 1200L),
            parse("""{"type":"toolFinished","id":"t1","ok":true,"detail":"完成","durationMs":1200}"""),
        )
    }

    @Test
    fun parses_usage_todo_and_title() {
        assertEquals(
            RunEvent.Usage(10, 5, 15, 2, 512),
            parse("""{"type":"usage","usage":{"promptTokens":10,"completionTokens":5,"totalTokens":15,"cachedTokens":2,"contextTokens":512}}"""),
        )
        assertEquals(
            RunEvent.TodoUpdated(listOf(RunEvent.Todo("first", "in_progress"))),
            parse("""{"type":"todoUpdated","todos":[{"content":"first","status":"in_progress"}]}"""),
        )
        assertEquals(
            RunEvent.TitleUpdated("新标题"),
            parse("""{"type":"titleUpdated","title":"新标题"}"""),
        )
    }

    @Test
    fun error_with_null_assistant_message_does_not_throw() {
        val event = parse("""{"type":"error","message":"boom","assistantMessage":null}""")
        assertEquals(RunEvent.Error("boom", null), event)
    }

    @Test
    fun error_with_missing_assistant_message_does_not_throw() {
        val event = parse("""{"type":"error","message":"boom"}""")
        assertEquals(RunEvent.Error("boom", null), event)
    }

    @Test
    fun cancelled_with_null_or_missing_assistant_does_not_throw() {
        assertEquals(
            RunEvent.Cancelled(null),
            parse("""{"type":"cancelled","assistantMessage":null}"""),
        )
        assertEquals(
            RunEvent.Cancelled(null),
            parse("""{"type":"cancelled"}"""),
        )
    }

    @Test
    fun done_with_null_assistant_message_is_malformed() {
        assertNull(parse("""{"type":"done","assistantMessage":null,"conversation":{"id":"c1"}}"""))
    }

    @Test
    fun artifact_with_null_or_missing_attachments_is_ignored() {
        assertNull(parse("""{"type":"artifact","attachments":null}"""))
        assertNull(parse("""{"type":"artifact"}"""))
    }
}
