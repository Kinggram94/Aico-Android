package com.aico.mobile

import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.api.isRetryableRequestFailure
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

/** Verifies that idempotent GETs retry while writes/uploads never duplicate. */
class AicoClientRetryTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun base() = server.url("/").toString().trimEnd('/')

    private fun client(
        normal: OkHttpClient = OkHttpClient(),
        media: OkHttpClient = normal,
    ): AicoClient = AicoClient(base(), "sess-1", normal, media)

    private fun statusBody() =
        """{"ok":true,"protocol":2,"version":"1.3.0","capabilities":["chat","comfy"]}"""

    @Test
    fun get_retries_twice_on_5xx_then_succeeds() = runTest {
        repeat(2) {
            server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"boom"}"""))
        }
        server.enqueue(MockResponse().setBody(statusBody()))

        val status = client().status()

        assertEquals(2, status.protocol)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun get_gives_up_after_two_retries() = runTest {
        repeat(3) {
            server.enqueue(MockResponse().setResponseCode(503).setBody("""{"error":"boom"}"""))
        }

        val error = runCatching { client().status() }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertEquals(503, (error as ApiException).status)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun status_pair_budget_retries_once() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"boom"}"""))
        server.enqueue(MockResponse().setBody(statusBody()))

        client().status(retries = 1)

        assertEquals(2, server.requestCount)
    }

    @Test
    fun get_retries_on_transport_failure() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setBody(statusBody()))

        val status = client().status()

        assertEquals(2, status.protocol)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun malformed_json_is_not_retried() = runTest {
        server.enqueue(MockResponse().setBody("not json"))

        val error = runCatching { client().status() }.exceptionOrNull()

        assertTrue(error != null)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun unauthorized_is_not_retried() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":"请先配对"}"""))

        val error = runCatching { client().status() }.exceptionOrNull()

        assertTrue(error is UnauthorizedException)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun events_404_is_not_retried() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(404).setBody("""{"error":"任务不存在或已结束"}""")
        )

        val error = runCatching { client().events("run-1", 0) }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertEquals(404, (error as ApiException).status)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun upload_is_not_retried() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"boom"}"""))
        server.enqueue(
            MockResponse().setBody("""{"id":"a1","name":"x.png","mime":"image/png","kind":"image","size":1}""")
        )

        val error = runCatching {
            client().uploadImage("c1", byteArrayOf(1), "image/png", "x.png")
        }.exceptionOrNull()

        assertTrue(error is ApiException)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun send_message_is_not_retried() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":"boom"}"""))

        runCatching { client().sendMessage("c1", "hi", emptyList()) }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun upload_uses_the_media_client() = runTest {
        server.enqueue(
            MockResponse().setBody("""{"id":"a1","name":"x.png","mime":"image/png","kind":"image","size":3}""")
        )
        val normalHits = AtomicInteger()
        val mediaHits = AtomicInteger()
        val normal = OkHttpClient.Builder()
            .addInterceptor { chain -> normalHits.incrementAndGet(); chain.proceed(chain.request()) }
            .build()
        val media = OkHttpClient.Builder()
            .addInterceptor { chain -> mediaHits.incrementAndGet(); chain.proceed(chain.request()) }
            .build()

        client(normal, media).uploadImage("c1", byteArrayOf(1, 2, 3), "image/png", "x.png")

        assertEquals(0, normalHits.get())
        assertEquals(1, mediaHits.get())
    }

    @Test
    fun download_uses_the_media_client() = runTest {
        server.enqueue(MockResponse().setBody("binary"))
        val normalHits = AtomicInteger()
        val mediaHits = AtomicInteger()
        val normal = OkHttpClient.Builder()
            .addInterceptor { chain -> normalHits.incrementAndGet(); chain.proceed(chain.request()) }
            .build()
        val media = OkHttpClient.Builder()
            .addInterceptor { chain -> mediaHits.incrementAndGet(); chain.proceed(chain.request()) }
            .build()

        val bytes = client(normal, media).downloadAttachment("a1")

        assertEquals("binary", bytes.toString(Charsets.UTF_8))
        assertEquals(0, normalHits.get())
        assertEquals(1, mediaHits.get())
    }

    @Test
    fun retryable_classifier_covers_transport_and_5xx_only() {
        assertTrue(isRetryableRequestFailure(ApiException(500, "boom")))
        assertTrue(isRetryableRequestFailure(SocketTimeoutException()))
        assertFalse(isRetryableRequestFailure(ApiException(404, "gone")))
        assertFalse(isRetryableRequestFailure(UnauthorizedException("请先配对")))
        assertFalse(isRetryableRequestFailure(IllegalStateException("decode")))
    }
}
