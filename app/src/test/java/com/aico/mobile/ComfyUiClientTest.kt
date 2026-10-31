package com.aico.mobile

import com.aico.mobile.data.comfyui.ComfyEvent
import com.aico.mobile.data.comfyui.ComfyException
import com.aico.mobile.data.comfyui.ComfyUiClient
import com.aico.mobile.data.comfyui.ComfyUrls
import com.aico.mobile.data.comfyui.collectOutputFiles
import com.aico.mobile.data.comfyui.extractInputOptions
import com.aico.mobile.data.comfyui.parseComfyEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ComfyUiClientTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(): ComfyUiClient = ComfyUiClient(server.url("/").toString())

    @Test
    fun normalizes_user_addresses() {
        assertEquals("http://192.168.1.5:8188", ComfyUrls.normalize("192.168.1.5"))
        assertEquals("http://192.168.1.5:8188", ComfyUrls.normalize(" http://192.168.1.5:8188/ "))
        assertEquals("http://host:9000", ComfyUrls.normalize("host:9000"))
        assertEquals("https://comfy.example.com:443", ComfyUrls.normalize("https://comfy.example.com/"))
        assertEquals("http://host:8188/comfy", ComfyUrls.normalize("http://host:8188/comfy/"))
        assertNull(ComfyUrls.normalize("ftp://host"))
        assertNull(ComfyUrls.normalize("   "))
    }

    @Test
    fun maps_aico_lan_code_to_comfy_default_port() {
        assertEquals(
            "http://192.168.1.5:8188",
            ComfyUrls.fromAicoPairing("http://192.168.1.5:4318"),
        )
        assertEquals(
            "http://10.0.2.2:8188",
            ComfyUrls.fromAicoPairing("http://10.0.2.2:4318"),
        )
        assertNull(ComfyUrls.fromAicoPairing("https://example.trycloudflare.com:443"))
        assertNull(ComfyUrls.fromAicoPairing("not a url"))
    }

    @Test
    fun reads_system_stats() = runTest {
        server.enqueue(MockResponse().setBody("""{"system":{"os":"linux"},"devices":[]}"""))
        val stats = client().systemStats()
        assertEquals("/system_stats", server.takeRequest().path)
        assertEquals("linux", stats["system"]!!.jsonObject["os"]!!.jsonPrimitive.content)
    }

    @Test
    fun uses_bearer_session_for_aico_comfy_proxy() = runTest {
        server.enqueue(MockResponse().setBody("""{"system":{},"devices":[]}"""))
        val proxy = ComfyUiClient(
            server.url("/api/comfy/proxy/").toString(),
            bearerToken = "session-1",
        )

        proxy.systemStats()

        val request = server.takeRequest()
        assertEquals("/api/comfy/proxy/system_stats", request.path)
        assertEquals("Bearer session-1", request.getHeader("Authorization"))
        assertTrue(proxy.isSecureProxy)
    }

    @Test
    fun clears_server_queue() = runTest {
        server.enqueue(MockResponse().setBody("""{}"""))

        client().clearQueue()

        val request = server.takeRequest()
        assertEquals("/queue", request.path)
        assertEquals("""{"clear":true}""", request.body.readUtf8())
    }

    @Test
    fun submits_prompt_with_client_id() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"prompt_id":"p-1","number":3,"node_errors":{}}""")
        )
        val prompt = Json.parseToJsonElement(
            """{"3":{"class_type":"KSampler","inputs":{"seed":1}}}"""
        ).jsonObject
        val result = client().submitPrompt(prompt, "client-1")

        val request = server.takeRequest()
        assertEquals("/prompt", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains("\"client_id\":\"client-1\""))
        assertTrue(body.contains("\"seed\":1"))
        assertEquals("p-1", result.promptId)
        assertEquals(3L, result.number)
    }

    @Test
    fun turns_validation_payload_into_chinese_error() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(400)
                .setBody(
                    """
                    {
                      "error": {"type":"prompt_outputs_failed_validation","message":"Prompt outputs failed validation","details":""},
                      "node_errors": {
                        "4": {
                          "class_type": "CheckpointLoaderSimple",
                          "errors": [
                            {"type":"value_not_in_list","message":"Value not in list","details":"ckpt_name: 'x' not in []"}
                          ]
                        }
                      }
                    }
                    """.trimIndent()
                )
        )
        val error = assertThrows(ComfyException::class.java) {
            runBlocking {
                client().submitPrompt(Json.parseToJsonElement("{}").jsonObject, "c")
            }
        }
        assertTrue(error.message!!.contains("工作流校验失败"))
        assertTrue(error.message!!.contains("节点 4"))
        assertTrue(error.message!!.contains("CheckpointLoaderSimple"))
        assertEquals(400, error.status)
    }

    @Test
    fun uploads_image_as_multipart() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"name":"aico.png","subfolder":"","type":"input"}""")
        )
        val uploaded = client().uploadImage(byteArrayOf(1, 2, 3), "image/png", "aico.png")

        val request = server.takeRequest()
        assertEquals("/upload/image", request.path)
        val body = request.body.readUtf8()
        assertTrue(body.contains("name=\"image\""))
        assertTrue(body.contains("name=\"overwrite\""))
        assertTrue(body.contains("true"))
        assertEquals("aico.png", uploaded.name)
        assertEquals("input", uploaded.type)
    }

    @Test
    fun downloads_view_bytes_with_query() = runTest {
        server.enqueue(MockResponse().setBody(Buffer().write(byteArrayOf(4, 5, 6))))
        val bytes = client().view("my image.png", "sub", "temp")

        val path = server.takeRequest().path!!
        assertTrue(path.startsWith("/view?"))
        assertTrue(path.contains("filename=my%20image.png"))
        assertTrue(path.contains("subfolder=sub"))
        assertTrue(path.contains("type=temp"))
        assertArrayEquals(byteArrayOf(4, 5, 6), bytes)
    }

    @Test
    fun missing_history_returns_null() = runTest {
        server.enqueue(MockResponse().setBody("{}"))
        assertNull(client().historyEntry("p-1"))
        assertEquals("/history/p-1", server.takeRequest().path)
    }

    @Test
    fun returns_history_entry_by_prompt_id() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"p-1":{"outputs":{"9":{"images":[{"filename":"a.png"}]}}}}""")
        )
        val entry = client().historyEntry("p-1")!!
        assertTrue(entry["outputs"] is kotlinx.serialization.json.JsonObject)
    }

    @Test
    fun deletes_queued_prompt() = runTest {
        server.enqueue(MockResponse().setBody("{}"))
        client().deleteQueued("p-1")
        val request = server.takeRequest()
        assertEquals("/queue", request.path)
        assertTrue(request.body.readUtf8().contains("\"delete\":[\"p-1\"]"))
    }

    @Test
    fun parses_executing_and_error_frames() {
        val done = parseComfyEvent("""{"type":"executing","data":{"node":null,"prompt_id":"p1"}}""")
        assertTrue(done is ComfyEvent.Executing)
        assertNull((done as ComfyEvent.Executing).node)

        val running = parseComfyEvent("""{"type":"executing","data":{"node":"3","prompt_id":"p1"}}""")
        assertEquals("3", (running as ComfyEvent.Executing).node)

        val error = parseComfyEvent(
            """{"type":"execution_error","data":{"prompt_id":"p1","node_id":"5","node_type":"KSampler","exception_message":"boom"}}"""
        )
        assertTrue(error is ComfyEvent.ExecutionError)
        assertEquals("KSampler", (error as ComfyEvent.ExecutionError).nodeType)
        assertEquals("boom", error.message)

        assertNull(parseComfyEvent("""{"type":"unknown","data":{}}"""))
        assertNull(parseComfyEvent("not json"))
    }

    @Test
    fun streams_websocket_events_and_closes_on_cancel() = runBlocking {
        val closed = CompletableDeferred<Unit>()
        server.enqueue(
            MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    webSocket.send("""{"type":"execution_start","data":{"prompt_id":"p1"}}""")
                    webSocket.send(
                        """{"type":"progress","data":{"value":2,"max":10,"prompt_id":"p1","node":"3"}}"""
                    )
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    closed.complete(Unit)
                }
            })
        )
        val events = withTimeout(10_000) {
            client().events("client-1").take(2).toList()
        }
        assertEquals(2, events.size)
        assertTrue(events[0] is ComfyEvent.ExecutionStart)
        val progress = events[1] as ComfyEvent.Progress
        assertEquals(2, progress.value)
        assertEquals(10, progress.max)
        assertEquals("/ws?clientId=client-1", server.takeRequest().path)
        // take(2) cancels the flow; the socket must be closed by awaitClose.
        withTimeout(5_000) { closed.await() }
    }

    @Test
    fun extracts_combo_options_from_object_info() {
        val info = Json.parseToJsonElement(
            """
            {
              "CheckpointLoaderSimple": {
                "input": {
                  "required": {
                    "ckpt_name": [["a.safetensors", "b.safetensors"], {"tooltip": "models"}]
                  }
                }
              }
            }
            """.trimIndent()
        ).jsonObject
        assertEquals(
            listOf("a.safetensors", "b.safetensors"),
            extractInputOptions(info, "CheckpointLoaderSimple", "ckpt_name"),
        )
        assertTrue(extractInputOptions(info, "CheckpointLoaderSimple", "missing").isEmpty())
    }

    @Test
    fun collects_output_files_from_history_outputs() {
        val outputs = Json.parseToJsonElement(
            """
            {
              "9": {
                "images": [
                  {"filename":"a.png","subfolder":"","type":"output"},
                  {"filename":"b.png","subfolder":"sub","type":"temp"}
                ]
              }
            }
            """.trimIndent()
        ).jsonObject
        val files = collectOutputFiles(outputs)
        assertEquals(2, files.size)
        assertEquals("a.png", files[0].filename)
        assertEquals("sub", files[1].subfolder)
    }
}
