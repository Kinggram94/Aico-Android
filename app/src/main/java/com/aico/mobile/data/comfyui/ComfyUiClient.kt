package com.aico.mobile.data.comfyui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/**
 * Normalizes the address a user typed for a ComfyUI instance.
 *
 * Accepts `host`, `host:port`, `http(s)://host[:port][/path]`; always returns a
 * scheme-qualified URL with an explicit port and no trailing slash (a reverse
 * proxy sub-path is kept). HTTPS without a port defaults to 443, everything else
 * to ComfyUI's usual 8188.
 */
object ComfyUrls {
    const val DEFAULT_PORT = 8188

    fun normalize(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        val withScheme = if ("://" in text) text else "http://$text"
        val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        val port = when {
            uri.port > 0 -> uri.port
            scheme == "https" -> 443
            else -> DEFAULT_PORT
        }
        val path = uri.path.orEmpty().trimEnd('/').let { if (it.startsWith("/")) it else "/$it" }
            .takeUnless { it == "/" }.orEmpty()
        return "$scheme://$host:$port$path"
    }

    /** Maps a LAN Aico code to the same host on ComfyUI's default port. */
    fun fromAicoPairing(pairBaseUrl: String): String? {
        val uri = runCatching { URI(pairBaseUrl.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("http", ignoreCase = true)) return null
        val host = uri.host?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
        return "http://$host:$DEFAULT_PORT"
    }
}

class ComfyException(message: String, val status: Int = 0) : IOException(message)

data class ComfySubmitResult(
    val promptId: String,
    val number: Long? = null,
    val nodeErrors: JsonObject = JsonObject(emptyMap()),
)

data class ComfyUploadedImage(
    val name: String,
    val subfolder: String = "",
    val type: String = "input",
)

/** One decoded frame from ComfyUI's `/ws` channel. */
sealed interface ComfyEvent {
    data class Status(val queueRemaining: Int?) : ComfyEvent
    data class ExecutionStart(val promptId: String) : ComfyEvent

    /** `node == null` means the prompt finished executing (ComfyUI sends it last). */
    data class Executing(val promptId: String, val node: String?) : ComfyEvent
    data class Progress(val promptId: String, val value: Int, val max: Int, val node: String?) : ComfyEvent
    data class Executed(val promptId: String, val node: String, val output: JsonObject) : ComfyEvent
    data class ExecutionError(
        val promptId: String,
        val nodeId: String?,
        val nodeType: String?,
        val message: String?,
    ) : ComfyEvent
    data class ExecutionSuccess(val promptId: String) : ComfyEvent
    data class ExecutionCached(val promptId: String, val nodes: List<String>) : ComfyEvent
}

/**
 * Thin, stateless HTTP/WebSocket layer for one ComfyUI instance.
 *
 * Timeouts follow the app's "never hang" rule: 5 s connect / 20 s read / 25 s
 * call. Redirects are not followed because a misconfigured reverse proxy should
 * surface instead of silently talking to another host.
 */
class ComfyUiClient(
    rawBaseUrl: String,
    username: String = "",
    password: String = "",
    bearerToken: String = "",
) {
    val baseUrl: String = ComfyUrls.normalize(rawBaseUrl)
        ?: throw IllegalArgumentException("ComfyUI 地址格式不正确")

    val isSecureProxy: Boolean = baseUrl.contains("/api/comfy/proxy")
    val supportsWebSocket: Boolean = !isSecureProxy

    private val authorization = bearerToken.trim().takeIf { it.isNotEmpty() }
        ?.let { "Bearer $it" }
        ?: username.trim().takeIf { it.isNotEmpty() }
            ?.let { Credentials.basic(it, password) }
    private val isPublic = baseUrl.startsWith("https://")
    private val http: OkHttpClient = if (isPublic) publicHttp else sharedHttp
    private val socketHttp: OkHttpClient = if (isPublic) publicSocketHttp else sharedSocketHttp
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun systemStats(): JsonObject = getJson("/system_stats")

    suspend fun queue(): JsonObject = getJson("/queue")

    suspend fun history(maxItems: Int = 32): JsonObject =
        getJson("/history?max_items=${maxItems.coerceAtLeast(1)}")

    /** Returns the single history entry, or null when ComfyUI has no record of it. */
    suspend fun historyEntry(promptId: String): JsonObject? {
        val text = try {
            executeText(get("/history/${URLEncoder.encode(promptId, "UTF-8")}"))
        } catch (error: ComfyException) {
            if (error.status == 404) return null else throw error
        }
        val root = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return null
        if (root.isEmpty()) return null
        val direct = root[promptId] as? JsonObject
        if (direct != null) return direct
        // Some builds answer with the entry itself instead of a prompt-id map.
        return root.takeIf { it["outputs"] is JsonObject || it["status"] is JsonObject }
    }

    suspend fun objectInfo(classType: String): JsonObject =
        getJson("/object_info/${URLEncoder.encode(classType, "UTF-8")}")

    suspend fun submitPrompt(prompt: JsonObject, clientId: String): ComfySubmitResult {
        val body = buildJsonObject {
            put("prompt", prompt)
            put("client_id", clientId)
        }
        val response = postJson("/prompt", body)
        val nodeErrors = (response["node_errors"] as? JsonObject) ?: JsonObject(emptyMap())
        val promptId = response["prompt_id"]?.jsonPrimitive?.contentOrNull
        if (promptId.isNullOrBlank()) {
            throw ComfyException(validationMessage(nodeErrors).ifBlank { "提交失败：ComfyUI 未返回任务编号" })
        }
        if (nodeErrors.isNotEmpty()) throw ComfyException(validationMessage(nodeErrors))
        return ComfySubmitResult(
            promptId = promptId,
            number = response["number"]?.jsonPrimitive?.longOrNull,
            nodeErrors = nodeErrors,
        )
    }

    suspend fun interrupt() {
        postIgnoringBody("/interrupt", JsonObject(emptyMap()))
    }

    suspend fun deleteQueued(promptId: String) {
        val body = buildJsonObject {
            put("delete", JsonArray(listOf(JsonPrimitive(promptId))))
        }
        postIgnoringBody("/queue", body)
    }

    suspend fun clearQueue() {
        postIgnoringBody(
            "/queue",
            buildJsonObject {
                put("clear", true)
            },
        )
    }

    suspend fun uploadImage(bytes: ByteArray, mime: String, name: String): ComfyUploadedImage {
        val safeName = name.substringAfterLast('/').substringAfterLast('\\').ifBlank { "image.png" }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "image",
                safeName,
                bytes.toRequestBody(mime.toMediaTypeOrNull() ?: "image/png".toMediaType()),
            )
            .addFormDataPart("overwrite", "true")
            .build()
        val text = executeText(
            Request.Builder()
                .url("$baseUrl/upload/image")
                .authorized()
                .post(body)
                .build()
        )
        val root = parseObject(text, "上传失败：ComfyUI 返回了无法解析的数据")
        val uploadedName = root["name"]?.jsonPrimitive?.contentOrNull
        if (uploadedName.isNullOrBlank()) throw ComfyException("上传失败：ComfyUI 未返回文件名")
        return ComfyUploadedImage(
            name = uploadedName,
            subfolder = root["subfolder"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            type = root["type"]?.jsonPrimitive?.contentOrNull ?: "input",
        )
    }

    suspend fun view(filename: String, subfolder: String, type: String): ByteArray {
        val url = "$baseUrl/view".toHttpUrl().newBuilder()
            .addQueryParameter("filename", filename)
            .addQueryParameter("subfolder", subfolder)
            .addQueryParameter("type", type)
            .build()
        return executeBytes(Request.Builder().url(url).authorized().get().build())
    }

    /**
     * Live `/ws` event stream for prompts submitted with [clientId]. The socket
     * is closed when the collector is cancelled; failures close the flow so the
     * caller can reconnect.
     */
    fun events(clientId: String): Flow<ComfyEvent> = callbackFlow {
        val request = Request.Builder().url(webSocketUrl(clientId)).authorized().build()
        val listener = object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) {
                parseComfyEvent(text)?.let { trySend(it) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                close(ComfyException("ComfyUI 进度连接已断开", response?.code ?: 0))
            }
        }
        val socket = socketHttp.newWebSocket(request, listener)
        awaitClose { socket.close(1000, "cancelled") }
    }.buffer(Channel.UNLIMITED)

    private fun webSocketUrl(clientId: String): String {
        val httpUrl = baseUrl.toHttpUrl()
        val scheme = if (httpUrl.isHttps) "wss" else "ws"
        val host = if (httpUrl.host.contains(':')) "[${httpUrl.host}]" else httpUrl.host
        val prefix = httpUrl.encodedPath.trimEnd('/')
        val encodedClient = URLEncoder.encode(clientId, "UTF-8")
        return "$scheme://$host:${httpUrl.port}$prefix/ws?clientId=$encodedClient"
    }

    private fun Request.Builder.authorized(): Request.Builder = apply {
        authorization?.let { header("Authorization", it) }
    }

    private fun get(path: String): Request =
        Request.Builder().url("$baseUrl$path").authorized().get().build()

    private suspend fun getJson(path: String): JsonObject =
        parseObject(executeText(get(path)), "ComfyUI 返回了无法解析的数据")

    private suspend fun postJson(path: String, body: JsonObject): JsonObject {
        val request = Request.Builder()
            .url("$baseUrl$path")
            .authorized()
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        return parseObject(executeText(request), "ComfyUI 返回了无法解析的数据")
    }

    /** For commands whose 200 response body is irrelevant (or empty). */
    private suspend fun postIgnoringBody(path: String, body: JsonObject) {
        val request = Request.Builder()
            .url("$baseUrl$path")
            .authorized()
            .post(body.toString().toRequestBody(jsonMedia))
            .build()
        executeText(request)
    }

    private fun parseObject(text: String, message: String): JsonObject =
        runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: throw ComfyException(message)

    private suspend fun executeText(request: Request): String = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) throw apiError(response.code, text)
                text
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: ComfyException) {
            throw error
        } catch (error: IOException) {
            throw friendly(error)
        }
    }

    private suspend fun executeBytes(request: Request): ByteArray = withContext(Dispatchers.IO) {
        try {
            http.newCall(request).execute().use { response ->
                val bytes = response.body?.bytes() ?: ByteArray(0)
                if (!response.isSuccessful) {
                    throw apiError(response.code, bytes.toString(Charsets.UTF_8))
                }
                bytes
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: ComfyException) {
            throw error
        } catch (error: IOException) {
            throw friendly(error)
        }
    }

    /** Turns ComfyUI's validation payload into a short Chinese message. */
    private fun apiError(code: Int, body: String): ComfyException {
        if (isPublic && code in 502..504) {
            return ComfyException(
                "ComfyUI 公网隧道暂时不可用（HTTP $code）：请确认电脑端 ComfyUI 已启动，且 Aico 的公网隧道仍在运行",
                code,
            )
        }
        val root = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull()
        val nodeText = validationMessage(root?.get("node_errors") as? JsonObject)
        val error = root?.get("error")
        val text = when (error) {
            is JsonObject -> listOfNotNull(
                (error["message"] as? JsonPrimitive)?.contentOrNull,
                (error["details"] as? JsonPrimitive)?.contentOrNull,
            ).filter { it.isNotBlank() }.joinToString("；")
            is JsonPrimitive -> error.contentOrNull.orEmpty()
            else -> ""
        }
        return when {
            nodeText.isNotBlank() -> ComfyException("工作流校验失败。$nodeText", code)
            text.isNotBlank() -> ComfyException("ComfyUI 返回错误：$text", code)
            else -> ComfyException("ComfyUI 请求失败（HTTP $code）", code)
        }
    }

    private fun validationMessage(nodeErrors: JsonObject?): String {
        if (nodeErrors == null || nodeErrors.isEmpty()) return ""
        return nodeErrors.entries.joinToString("；") { (nodeId, element) ->
            val node = element as? JsonObject
            val classType = node?.get("class_type")?.jsonPrimitive?.contentOrNull.orEmpty()
            val details = (node?.get("errors") as? JsonArray)?.mapNotNull { item ->
                val error = item as? JsonObject ?: return@mapNotNull null
                val message = error["message"]?.jsonPrimitive?.contentOrNull
                val detail = error["details"]?.jsonPrimitive?.contentOrNull
                listOfNotNull(message, detail).filter { it.isNotBlank() }.joinToString("，")
                    .takeIf { it.isNotBlank() }
            }.orEmpty()
            "节点 $nodeId${if (classType.isNotBlank()) "（$classType）" else ""}：${details.joinToString("；")}"
        }
    }

    private fun friendly(error: IOException): IOException {
        val message = when (error) {
            is SocketTimeoutException, is InterruptedIOException ->
                if (isPublic) {
                    "连接 ComfyUI 公网隧道超时：公网链路当前较慢或隧道未就绪，请稍后重试"
                } else {
                    "连接 ComfyUI 超时：请确认电脑已开启 Aico 的「允许局域网访问」并重启 ComfyUI"
                }
            is ConnectException ->
                if (isPublic) {
                    "无法连接 ComfyUI 公网隧道：桌面端重启或重开隧道后地址会变化，请重新扫码"
                } else {
                    "无法连接 ComfyUI：请确认电脑已启动 ComfyUI，并开启 Aico 的「允许局域网访问」"
                }
            is UnknownHostException ->
                if (isPublic) "无法解析 ComfyUI 公网地址" else "无法解析 ComfyUI 地址"
            else -> "无法连接 ComfyUI：${error.message ?: "网络错误"}"
        }
        return IOException(message, error)
    }

    private companion object {
        /** LAN client: fail quickly so a wrong address is obvious. */
        private val sharedHttp: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(90, TimeUnit.SECONDS)
                .followRedirects(false)
                .followSslRedirects(false)
                .build()
        }

        /** Public quick tunnels spend extra time on DNS, TLS and Cloudflare hops. */
        private val publicHttp: OkHttpClient by lazy {
            sharedHttp.newBuilder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .callTimeout(180, TimeUnit.SECONDS)
                .writeTimeout(180, TimeUnit.SECONDS)
                .build()
        }

        /** WebSockets idle between events, so timeouts are disabled. */
        private val sharedSocketHttp: OkHttpClient by lazy {
            sharedHttp.newBuilder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .callTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(20, TimeUnit.SECONDS)
                .build()
        }

        private val publicSocketHttp: OkHttpClient by lazy {
            publicHttp.newBuilder()
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .callTimeout(0, TimeUnit.MILLISECONDS)
                .pingInterval(20, TimeUnit.SECONDS)
                .build()
        }
    }
}

/**
 * Parses one ComfyUI WebSocket frame. Unknown or malformed frames are ignored so
 * a protocol addition never breaks progress reporting.
 */
internal fun parseComfyEvent(text: String): ComfyEvent? {
    val root = runCatching { Json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return null
    val type = root["type"]?.jsonPrimitive?.contentOrNull ?: return null
    val data = root["data"] as? JsonObject ?: return null
    val promptId = data["prompt_id"]?.jsonPrimitive?.contentOrNull.orEmpty()
    return when (type) {
        "status" -> ComfyEvent.Status(
            queueRemaining = ((data["status"] as? JsonObject)?.get("exec_info") as? JsonObject)
                ?.get("queue_remaining")?.jsonPrimitive?.intOrNull
        )
        "execution_start" -> promptId.takeIf { it.isNotBlank() }?.let {
            ComfyEvent.ExecutionStart(it)
        }
        "executing" -> ComfyEvent.Executing(
            promptId = promptId,
            node = (data["node"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull,
        )
        "progress" -> ComfyEvent.Progress(
            promptId = promptId,
            value = data["value"]?.jsonPrimitive?.intOrNull ?: 0,
            max = data["max"]?.jsonPrimitive?.intOrNull ?: 0,
            node = (data["node"] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull,
        )
        "executed" -> promptId.takeIf { it.isNotBlank() }?.let {
            ComfyEvent.Executed(
                promptId = it,
                node = data["node"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                output = (data["output"] as? JsonObject) ?: JsonObject(emptyMap()),
            )
        }
        "execution_error" -> ComfyEvent.ExecutionError(
            promptId = promptId,
            nodeId = data["node_id"]?.jsonPrimitive?.contentOrNull,
            nodeType = data["node_type"]?.jsonPrimitive?.contentOrNull,
            message = data["exception_message"]?.jsonPrimitive?.contentOrNull,
        )
        "execution_success" -> promptId.takeIf { it.isNotBlank() }?.let {
            ComfyEvent.ExecutionSuccess(it)
        }
        "execution_cached" -> ComfyEvent.ExecutionCached(
            promptId = promptId,
            nodes = (data["nodes"] as? JsonArray)?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: emptyList(),
        )
        else -> null
    }
}

/** Prompt ids currently listed under `queue_running` / `queue_pending`. */
internal fun queuePromptIds(queue: JsonObject, key: String): List<String> {
    val entries = queue[key] as? JsonArray ?: return emptyList()
    return entries.mapNotNull { entry ->
        (entry as? JsonArray)?.getOrNull(1)?.jsonPrimitive?.contentOrNull
    }
}
