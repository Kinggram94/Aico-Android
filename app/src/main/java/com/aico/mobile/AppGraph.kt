package com.aico.mobile

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.comfyui.ComfyUiRepository
import com.aico.mobile.data.dto.WorkflowInfo
import com.aico.mobile.data.store.ConnectionStore
import com.aico.mobile.data.store.SavedConnection
import com.aico.mobile.data.store.SecureSession
import com.aico.mobile.util.BaseUrls
import com.aico.mobile.util.ErrorMessages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.URI
import java.util.concurrent.TimeUnit

/** Coarse health of the link to the paired desktop. */
enum class LinkState {
    Unknown,
    Online,
    Offline,
    Expired,
}

data class ActiveSession(
    val connection: SavedConnection,
    val client: AicoClient,
    val protocol: Int,
    val capabilities: Set<String>,
) {
    val supportsComfy: Boolean get() = capabilities.contains("comfy")
    val supportsThumbnails: Boolean get() = capabilities.contains("thumb")
}

class AppGraph(context: Context) {
    private val app = context.applicationContext

    fun appContext(): android.content.Context = app
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store = ConnectionStore(app)
    private val secure = SecureSession(app)

    /** Normal API traffic: a status/restore call may never hang for two minutes. */
    private val http = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /** Derived client for large uploads/downloads only. */
    private val mediaHttp = http.newBuilder()
        .callTimeout(120, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    private val _connections = MutableStateFlow<List<SavedConnection>>(emptyList())
    val connections: StateFlow<List<SavedConnection>> = _connections.asStateFlow()

    private val _active = MutableStateFlow<ActiveSession?>(null)
    val active: StateFlow<ActiveSession?> = _active.asStateFlow()

    private val _linkState = MutableStateFlow(LinkState.Unknown)
    val linkState: StateFlow<LinkState> = _linkState.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    /** Kept for the current banner; mirrors [linkState] == Expired. */
    private val _expired = MutableStateFlow(false)
    val expired: StateFlow<Boolean> = _expired.asStateFlow()

    private val _networkAvailable = MutableStateFlow(true)
    val networkAvailable: StateFlow<Boolean> = _networkAvailable.asStateFlow()

    /** Emits whenever a usable network appears; screens use it to resume polling. */
    private val _networkEvents = MutableSharedFlow<Unit>(
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val networkEvents: SharedFlow<Unit> = _networkEvents.asSharedFlow()

    val selectedWorkflow = MutableStateFlow<WorkflowInfo?>(null)

    /** Direct ComfyUI mode; independent from the paired Aico desktop. */
    val comfy = ComfyUiRepository(app)

    private val linkMutex = Mutex()

    /** Restore is a once-per-process startup step; later failures must not bounce
     *  the user out of the pairing screen after an explicit disconnect. */
    private var restoreAttempted = false

    private val connectivity: ConnectivityManager? =
        runCatching { app.getSystemService(ConnectivityManager::class.java) }.getOrNull()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _networkAvailable.value = true
            _networkEvents.tryEmit(Unit)
            if (_active.value != null) {
                scope.launch { refreshLink() }
            }
        }

        override fun onLost(network: Network) {
            _networkAvailable.value = false
            markOffline("网络已断开")
        }
    }

    private var networkCallbackRegistered = false

    init {
        scope.launch {
            store.connections.collect { _connections.value = it }
        }
        _networkAvailable.value = runCatching { connectivity?.activeNetwork != null }.getOrDefault(true)
        networkCallbackRegistered = runCatching {
            connectivity?.registerDefaultNetworkCallback(networkCallback)
            true
        }.getOrDefault(false)
    }

    /**
     * Loads the saved connections and activates the most recently used one from
     * local cache only. Returns as soon as the cache is read; the health check
     * runs in the background so the UI never waits on the network at startup.
     */
    suspend fun restore() {
        if (restoreAttempted || _active.value != null) return
        restoreAttempted = true
        val list = runCatching { store.all() }.getOrDefault(_connections.value)
        if (list.isEmpty()) return
        for (item in list.sortedByDescending { it.lastUsedAt }) {
            if (activateFromCache(item, touch = false) != null) {
                scope.launch { refreshLink() }
                return
            }
        }
    }

    suspend fun pair(
        baseUrlRaw: String,
        token: String,
        name: String?,
        comfyUrl: String? = null,
    ): Result<ActiveSession> = resultOf {
        val baseUrl = BaseUrls.normalize(baseUrlRaw) ?: error("地址格式不正确")
        val pair = AicoClient.pair(baseUrl, token, http)
        val client = AicoClient(baseUrl, pair.session, http, mediaHttp)
        val status = try {
            // Pairing already succeeded; one retry absorbs a single network blip.
            client.status(retries = 1)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: UnauthorizedException) {
            setExpired(ErrorMessages.EXPIRED)
            throw error
        } catch (error: IOException) {
            throw IOException("配对成功，但无法读取设备信息：${ErrorMessages.messageFor(error)}")
        }
        val capabilities = if (status.protocol >= 2) status.capabilities else emptyList()
        val item = SavedConnection(
            id = baseUrl,
            name = name?.takeIf { it.isNotBlank() } ?: runCatching { URI(baseUrl).host }.getOrNull().orEmpty(),
            baseUrl = baseUrl,
            mode = if (baseUrl.startsWith("https://")) "public" else "lan",
            lastUsedAt = System.currentTimeMillis(),
            protocol = status.protocol,
            capabilities = capabilities,
        )
        val idsBefore = store.all().map { it.id }.toSet()
        withContext(Dispatchers.IO) { secure.save(item.id, pair.session) }
        store.save(item)
        val idsAfter = store.all().map { it.id }.toSet()
        (idsBefore - idsAfter).forEach { evictedId ->
            withContext(Dispatchers.IO) { secure.remove(evictedId) }
        }
        val active = ActiveSession(item, client, item.protocol, item.capabilities.toSet()).also {
            _active.value = it
            setOnline()
        }
        // A public pairing QR carries the matching ComfyUI tunnel. Adopt it in
        // the app scope so leaving the pairing screen cannot cancel the probe.
        comfyUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { target ->
            scope.launch {
                val secureProxy = target.contains("/api/comfy/proxy")
                val bearer = if (secureProxy) pair.session else ""
                val first = comfy.setConnection(
                    rawBaseUrl = target,
                    name = if (secureProxy) "Aico 安全 ComfyUI" else "ComfyUI",
                    bearerToken = bearer,
                )
                if (first.isFailure) {
                    // A freshly created tunnel can answer 5xx for a moment.
                    delay(2_500)
                    comfy.setConnection(
                        rawBaseUrl = target,
                        name = if (secureProxy) "Aico 安全 ComfyUI" else "ComfyUI",
                        bearerToken = bearer,
                    )
                }
            }
        }
        active
    }

    /**
     * Activates a saved connection from cache and returns immediately. A missing
     * local session is the only failure; network trouble never blocks selection
     * and is reflected through [linkState] by the background health check.
     */
    suspend fun select(id: String): Result<ActiveSession> = resultOf {
        val item = store.all().firstOrNull { it.id == id } ?: error("连接不存在")
        val active = activateFromCache(item, touch = true) ?: error("请重新扫码配对")
        scope.launch { refreshLink() }
        active
    }

    /**
     * Checks `/api/status` (already retried twice inside the client) and folds the
     * outcome into [linkState]. 401 marks the pairing expired; transport/5xx keeps
     * the session active but marks the link offline.
     */
    suspend fun refreshLink(): LinkState = linkMutex.withLock {
        val current = _active.value ?: run {
            _linkState.value = LinkState.Unknown
            _expired.value = false
            _lastError.value = null
            return LinkState.Unknown
        }
        try {
            val status = current.client.status()
            val stillActive = _active.value
            // Pair/select/disconnect may have replaced the session while the
            // status call was in flight; never apply a stale verdict.
            if (stillActive !== current) {
                return@withLock _linkState.value
            }
            val capabilities = if (status.protocol >= 2) status.capabilities.toSet() else emptySet()
            val connection = current.connection.copy(
                protocol = status.protocol,
                capabilities = capabilities.toList(),
            )
            _active.value = current.copy(
                connection = connection,
                protocol = status.protocol,
                capabilities = capabilities,
            )
            if (connection != current.connection) {
                runCatching { store.save(connection) }
            }
            setOnline()
            LinkState.Online
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: UnauthorizedException) {
            setExpired(ErrorMessages.EXPIRED)
            LinkState.Expired
        } catch (error: Exception) {
            setOffline(ErrorMessages.messageFor(error))
            LinkState.Offline
        }
    }

    /** Explicit user retry; same semantics as [refreshLink]. */
    suspend fun retryLink(): LinkState {
        val state = refreshLink()
        // A manual retry that restores the link should also wake screens whose
        // polling budget ran out without an OS network change.
        if (state == LinkState.Online) _networkEvents.tryEmit(Unit)
        return state
    }

    suspend fun remove(id: String) {
        store.remove(id)
        withContext(Dispatchers.IO) { secure.remove(id) }
        if (_active.value?.connection?.id == id) disconnect()
    }

    fun disconnect() {
        _active.value = null
        _expired.value = false
        _linkState.value = LinkState.Unknown
        _lastError.value = null
    }

    fun markExpired(message: String = ErrorMessages.EXPIRED) {
        setExpired(message)
    }

    fun clearExpired() {
        _expired.value = false
        _lastError.value = null
        if (_linkState.value == LinkState.Expired) _linkState.value = LinkState.Unknown
    }

    /** A poll exhausted its budget (or the OS reported a lost network). */
    fun markOffline(message: String? = null) {
        if (_active.value == null) return
        setOffline(message)
    }

    /** Any successful request proves the link is usable again. */
    fun markOnline() {
        if (_active.value == null) return
        // Expired is only cleared by a successful status check or re-pairing.
        if (_linkState.value == LinkState.Expired) return
        setOnline()
    }

    /** Unregisters the network callback; called from Application.onTerminate. */
    fun shutdown() {
        if (networkCallbackRegistered) {
            runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        comfy.close()
        scope.cancel()
    }

    private suspend fun activateFromCache(item: SavedConnection, touch: Boolean): ActiveSession? {
        val session = withContext(Dispatchers.IO) { secure.load(item.id) } ?: return null
        val now = System.currentTimeMillis()
        val connection = if (touch) item.copy(lastUsedAt = now) else item
        val client = AicoClient(connection.baseUrl, session, http, mediaHttp)
        val active = ActiveSession(connection, client, connection.protocol, connection.capabilities.toSet())
        _active.value = active
        _expired.value = false
        _linkState.value = LinkState.Unknown
        _lastError.value = null
        if (touch) store.save(connection)
        return active
    }

    private fun setOnline() {
        _linkState.value = LinkState.Online
        _lastError.value = null
        _expired.value = false
    }

    private fun setOffline(message: String?) {
        if (_linkState.value == LinkState.Expired) return
        _linkState.value = LinkState.Offline
        _lastError.value = message
    }

    private fun setExpired(message: String) {
        _linkState.value = LinkState.Expired
        _lastError.value = message
        _expired.value = true
    }

    /** Wraps a suspending operation, rethrowing cancellation and keeping other failures in the Result. */
    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }
}
