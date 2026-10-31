package com.aico.mobile.data.api

import com.aico.mobile.data.dto.ApprovalRequest
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.BranchResponse
import com.aico.mobile.data.dto.Conversation
import com.aico.mobile.data.dto.EventsResponse
import com.aico.mobile.data.dto.Message
import com.aico.mobile.data.dto.PairRequest
import com.aico.mobile.data.dto.PairResponse
import com.aico.mobile.data.dto.RunRequest
import com.aico.mobile.data.dto.RunResponse
import com.aico.mobile.data.dto.SendMessageRequest
import com.aico.mobile.data.dto.SendMessageResponse
import com.aico.mobile.data.dto.Skill
import com.aico.mobile.data.dto.StatusResponse
import com.aico.mobile.data.dto.WorkflowListResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder

class AicoClient(
    val baseUrl: String,
    val session: String,
    private val http: OkHttpClient,
    /** Longer-timeout client used for uploads and attachment downloads. */
    private val mediaHttp: OkHttpClient = http,
    private val json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false },
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun status(retries: Int = DEFAULT_GET_RETRIES): StatusResponse =
        get("/api/status", retries)

    suspend fun workflows(retries: Int = DEFAULT_GET_RETRIES): WorkflowListResponse =
        get("/api/comfy/workflows", retries)

    suspend fun conversations(retries: Int = DEFAULT_GET_RETRIES): List<Conversation> =
        get("/api/conversations", retries)

    suspend fun createConversation(): Conversation =
        post("/api/conversations", "{}")

    /** Deletes a conversation and its stored messages on the desktop. */
    suspend fun deleteConversation(id: String) {
        deleteUnit("/api/conversations/$id")
    }

    suspend fun messages(
        conversationId: String,
        retries: Int = DEFAULT_GET_RETRIES,
    ): List<Message> =
        get("/api/conversations/$conversationId/messages", retries)

    suspend fun run(request: RunRequest): RunResponse =
        post("/api/comfy/runs", json.encodeToString(RunRequest.serializer(), request))

    suspend fun sendMessage(
        conversationId: String,
        content: String,
        attachmentIds: List<String>,
        skillIds: List<String> = emptyList(),
    ): SendMessageResponse = post(
        "/api/conversations/$conversationId/messages",
        json.encodeToString(
            SendMessageRequest.serializer(),
            SendMessageRequest(
                content = content,
                attachmentIds = attachmentIds,
                skillIds = skillIds,
            ),
        ),
    )

    suspend fun regenerate(
        conversationId: String,
        assistantMessageId: String,
    ): SendMessageResponse = post(
        "/api/conversations/$conversationId/messages/$assistantMessageId/regenerate",
        "{}",
    )

    suspend fun branch(conversationId: String, messageId: String): BranchResponse = post(
        "/api/conversations/$conversationId/branch",
        kotlinx.serialization.json.buildJsonObject {
            put("messageId", kotlinx.serialization.json.JsonPrimitive(messageId))
        }.toString(),
    )

    suspend fun skills(): List<Skill> = get("/api/skills")

    suspend fun events(
        runId: String,
        since: Int,
        retries: Int = DEFAULT_GET_RETRIES,
    ): EventsResponse =
        get("/api/runs/$runId/events?since=$since", retries)

    suspend fun cancel(runId: String) {
        postUnit("/api/runs/$runId/cancel")
    }

    suspend fun approve(id: String, approved: Boolean) {
        postUnit(
            "/api/approvals/$id",
            json.encodeToString(ApprovalRequest.serializer(), ApprovalRequest(approved)),
        )
    }

    suspend fun uploadImage(
        conversationId: String,
        bytes: ByteArray,
        mime: String,
        name: String,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): Attachment {
        val encodedName = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
        val request = Request.Builder()
            .url("$baseUrl/api/conversations/$conversationId/attachments")
            .header("Authorization", "Bearer $session")
            .header("X-Filename", encodedName)
            .post(ProgressRequestBody(bytes, mime.toMediaType(), onProgress))
            .build()
        return execute(request, mediaHttp)
    }

    suspend fun downloadAttachment(id: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("$baseUrl/api/attachments/$id")
            .header("Authorization", "Bearer $session")
            .get()
            .build()
        mediaHttp.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw apiError(response.code, bytes.toString(Charsets.UTF_8), json)
            }
            bytes
        }
    }

    fun attachmentUrl(id: String): String = "$baseUrl/api/attachments/$id"

    /** Small cached preview for chat grids; full bytes only load in the viewer. */
    fun attachmentThumbUrl(id: String): String = "$baseUrl/api/attachments/$id/thumb"

    /**
     * Idempotent GET with a small retry budget. Only transport failures and 5xx
     * responses are retried; 401/4xx and malformed payloads surface immediately.
     */
    private suspend inline fun <reified T> get(
        path: String,
        retries: Int = DEFAULT_GET_RETRIES,
    ): T {
        val request = Request.Builder()
            .url(baseUrl + path)
            .header("Authorization", "Bearer $session")
            .get()
            .build()
        var attempt = 0
        while (true) {
            try {
                return execute<T>(request, http)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                if (attempt >= retries || !isRetryableRequestFailure(error)) throw error
                delay(RETRY_BACKOFF_MS.getOrElse(attempt) { RETRY_BACKOFF_MS.last() })
                attempt += 1
            }
        }
    }

    private suspend inline fun <reified T> post(path: String, body: String): T =
        execute(
            Request.Builder()
                .url(baseUrl + path)
                .header("Authorization", "Bearer $session")
                .post(body.toRequestBody(jsonMedia))
                .build()
        )

    private suspend fun postUnit(path: String, body: String = "{}") {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(baseUrl + path)
                .header("Authorization", "Bearer $session")
                .post(body.toRequestBody(jsonMedia))
                .build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw apiError(response.code, response.body?.string().orEmpty(), json)
                }
            }
        }
    }

    private suspend fun deleteUnit(path: String) {
        withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(baseUrl + path)
                .header("Authorization", "Bearer $session")
                .delete()
                .build()
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw apiError(response.code, response.body?.string().orEmpty(), json)
                }
            }
        }
    }

    private suspend inline fun <reified T> execute(
        request: Request,
        client: OkHttpClient = http,
    ): T =
        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw apiError(response.code, text, json)
                if (text.isBlank()) throw ApiException(response.code, "服务器返回为空")
                json.decodeFromString<T>(text)
            }
        }

    companion object {
        /** Initial request plus two retries for idempotent GETs. */
        const val DEFAULT_GET_RETRIES = 2

        /** Short backoff between idempotent GET attempts. */
        private val RETRY_BACKOFF_MS = longArrayOf(300, 900)

        suspend fun pair(
            baseUrl: String,
            token: String,
            http: OkHttpClient,
            json: Json = Json { ignoreUnknownKeys = true; explicitNulls = false },
        ): PairResponse = withContext(Dispatchers.IO) {
            val body = json.encodeToString(PairRequest.serializer(), PairRequest(token))
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url("$baseUrl/api/pair")
                .post(body)
                .build()
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw apiError(response.code, text, json)
                json.decodeFromString<PairResponse>(text)
            }
        }
    }
}

/** True for failures worth another GET attempt: transport errors and HTTP 5xx. */
internal fun isRetryableRequestFailure(error: Throwable): Boolean =
    (error is ApiException && error.status >= 500) ||
        (error is IOException && error !is ApiException)

internal fun apiError(code: Int, text: String, json: Json): IOException {
    val message = runCatching {
        json.parseToJsonElement(text).jsonObject["error"]?.jsonPrimitive?.content
    }.getOrNull() ?: if (text.isBlank()) "请求失败（$code）" else text.take(200)
    return if (code == 401) UnauthorizedException(message) else ApiException(code, message)
}
