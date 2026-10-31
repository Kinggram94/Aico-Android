package com.aico.mobile

import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.RunRequest
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AicoClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(): AicoClient {
        val base = server.url("/").toString().trimEnd('/')
        return AicoClient(base, "sess-1", OkHttpClient())
    }

    @Test
    fun sends_bearer_and_parses_workflows() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"comfy":{"state":"running","detail":""},"workflows":[{"filename":"a.json","name":"A","runnable":true}]}"""
            )
        )
        val response = client().workflows()
        val request = server.takeRequest()
        assertEquals("Bearer sess-1", request.getHeader("Authorization"))
        assertEquals("/api/comfy/workflows", request.path)
        assertEquals("running", response.comfy.state)
        assertEquals("A", response.workflows.single().name)
    }

    @Test
    fun maps_401_to_unauthorized() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"请先配对"}"""))
        val error = runCatching { client().status() }.exceptionOrNull()
        assertTrue(error is UnauthorizedException)
        assertEquals("请先配对", error!!.message)
    }

    @Test
    fun posts_run_request_as_camel_case() = runTest {
        server.enqueue(MockResponse().setBody("""{"runId":"r1","conversationId":"c1"}"""))
        val response = client().run(
            RunRequest(conversationId = "c1", filename = "a.json", prompt = "hi")
        )
        val body = server.takeRequest().body.readUtf8()
        assertTrue(body.contains("\"conversationId\":\"c1\""))
        assertEquals("r1", response.runId)
    }

    @Test
    fun uploads_image_with_encoded_filename() = runTest {
        server.enqueue(MockResponse().setBody("""{"id":"a1","name":"my image.png","mime":"image/png","kind":"image","size":3}"""))
        val attachment: Attachment = client().uploadImage(
            conversationId = "c1",
            bytes = byteArrayOf(1, 2, 3),
            mime = "image/png",
            name = "my image.png",
        )
        val request = server.takeRequest()
        assertEquals("my%20image.png", request.getHeader("X-Filename"))
        assertEquals("image/png", request.getHeader("Content-Type"))
        assertEquals("a1", attachment.id)
    }

    @Test
    fun deletes_conversation_with_delete_and_bearer() = runTest {
        server.enqueue(MockResponse().setBody("""{"ok":true}"""))
        client().deleteConversation("c1")
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/api/conversations/c1", request.path)
        assertEquals("Bearer sess-1", request.getHeader("Authorization"))
    }

    @Test
    fun maps_delete_401_to_unauthorized() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"请先配对"}"""))
        val error = runCatching { client().deleteConversation("c1") }.exceptionOrNull()
        assertTrue(error is UnauthorizedException)
        assertEquals("请先配对", error!!.message)
    }
}
