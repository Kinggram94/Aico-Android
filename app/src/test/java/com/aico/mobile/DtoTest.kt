package com.aico.mobile

import com.aico.mobile.data.dto.RunRequest
import com.aico.mobile.data.dto.WorkflowListResponse
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DtoTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun decodes_workflow_list_with_unknown_fields() {
        val raw = """
            {"comfy":{"state":"running","detail":""},
             "workflows":[{"filename":"a/b.json","name":"B","folder":"a","kind":"image",
             "models":["m"],"promptMode":"structured","hasNegative":true,
             "requiresMedia":false,"mediaTargets":[],"supportsResolution":true,
             "resolution":{"multiple":64,"currentWidth":1024,"currentHeight":1024,
             "currentRatio":"1:1","currentMegapixels":1.0},"outputs":["image"],
             "runnable":true,"runNote":null,"futureField":42}],
             "extra":true}
        """.trimIndent()
        val parsed = json.decodeFromString<WorkflowListResponse>(raw)
        assertEquals("running", parsed.comfy.state)
        assertEquals("structured", parsed.workflows[0].promptMode)
        assertTrue(parsed.workflows[0].supportsResolution)
        assertEquals(64, parsed.workflows[0].resolution!!.multiple)
    }

    @Test
    fun encodes_run_request_in_camel_case_without_nulls() {
        val encoded = json.encodeToString(
            RunRequest.serializer(),
            RunRequest(conversationId = "c1", filename = "a.json", prompt = "hi")
        )
        assertTrue(encoded.contains("\"conversationId\":\"c1\""))
        assertTrue(!encoded.contains("negativePrompt"))
    }
}
