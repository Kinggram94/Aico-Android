package com.aico.mobile.data.comfyui

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URI
import java.util.UUID

internal data class ComfyOutputFile(
    val filename: String,
    val subfolder: String,
    val type: String,
)

/** Live sampling progress reported by ComfyUI for the watched prompt. */
data class ComfyProgress(
    val value: Int,
    val max: Int,
    val node: String? = null,
)

/** Pulls every downloadable `filename/subfolder/type` triple out of a history entry. */
internal fun collectOutputFiles(outputs: JsonObject): List<ComfyOutputFile> {
    val found = LinkedHashMap<String, ComfyOutputFile>()
    for ((_, nodeElement) in outputs) {
        val node = nodeElement as? JsonObject ?: continue
        for ((_, value) in node) {
            val items = value as? JsonArray ?: continue
            for (item in items) {
                val file = item as? JsonObject ?: continue
                val filename = file["filename"]?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it.isNotBlank() } ?: continue
                val subfolder = file["subfolder"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val type = file["type"]?.jsonPrimitive?.contentOrNull ?: "output"
                found.getOrPut("$type/$subfolder/$filename") {
                    ComfyOutputFile(filename, subfolder, type)
                }
            }
        }
    }
    return found.values.toList()
}

internal fun mimeFor(filename: String): String = when (filename.substringAfterLast('.').lowercase()) {
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "bmp" -> "image/bmp"
    "mp4" -> "video/mp4"
    "webm" -> "video/webm"
    else -> "application/octet-stream"
}

/** Reads the combo options for one input from `/object_info`. */
internal fun extractInputOptions(
    objectInfo: JsonObject,
    classType: String,
    inputName: String,
): List<String> {
    val classObject = objectInfo[classType] as? JsonObject ?: objectInfo
    val input = classObject["input"] as? JsonObject ?: classObject
    val spec = ((input["required"] as? JsonObject)?.get(inputName)
        ?: (input["optional"] as? JsonObject)?.get(inputName)) as? JsonArray
        ?: return emptyList()
    val first = spec.firstOrNull() ?: return emptyList()
    if (first is JsonArray) {
        return first.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.takeIf { v -> v.isNotBlank() } }
    }
    if (first is JsonPrimitive && first.contentOrNull == "COMBO") {
        val meta = spec.getOrNull(1) as? JsonObject
        val options = meta?.get("options") as? JsonArray
        return options?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
    }
    return emptyList()
}

/**
 * Coordinates direct ComfyUI mode: connection, imported workflows, submission
 * and local job/gallery state.
 *
 * Jobs are written locally before submission and reconciled against `/queue`
 * and `/history`, so a process restart never re-submits a prompt.
 */
class ComfyUiRepository(
    context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val store = ComfyUiStore(context)
    private val credentials = ComfyCredentialStore(context)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    private val _connection = MutableStateFlow<ComfyConnection?>(null)
    val connection: StateFlow<ComfyConnection?> = _connection.asStateFlow()

    private val _savedServers = MutableStateFlow(store.savedServers())
    val savedServers: StateFlow<List<ComfySavedServer>> = _savedServers.asStateFlow()

    private val _workflows = MutableStateFlow<List<ComfyWorkflowSummary>>(emptyList())
    val workflows: StateFlow<List<ComfyWorkflowSummary>> = _workflows.asStateFlow()

    private val _selected = MutableStateFlow<ComfyWorkflow?>(null)
    val selected: StateFlow<ComfyWorkflow?> = _selected.asStateFlow()

    private val _gallery = MutableStateFlow<List<ComfyJob>>(emptyList())
    val gallery: StateFlow<List<ComfyJob>> = _gallery.asStateFlow()

    private val _activeJobs = MutableStateFlow<List<ComfyJob>>(emptyList())
    val activeJobs: StateFlow<List<ComfyJob>> = _activeJobs.asStateFlow()

    private val _progressByPrompt = MutableStateFlow<Map<String, ComfyProgress>>(emptyMap())
    val progressByPrompt: StateFlow<Map<String, ComfyProgress>> = _progressByPrompt.asStateFlow()

    private val _queuePaused = MutableStateFlow(false)
    val queuePaused: StateFlow<Boolean> = _queuePaused.asStateFlow()

    /** Compatibility view for screens that only need the most recent active task. */
    val activeJob: StateFlow<ComfyJob?> = _activeJobs
        .map { jobs -> jobs.firstOrNull() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    /** Compatibility view for screens that only need one progress value. */
    val progress: StateFlow<ComfyProgress?> = _progressByPrompt
        .map { values -> values.values.firstOrNull() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    private var client: ComfyUiClient? = null
    private var dispatcher: Job? = null
    private val watchers = java.util.concurrent.ConcurrentHashMap<String, Job>()

    @Volatile
    private var paused = false

    private val submitMutex = Mutex()
    private val jobMutex = Mutex()
    private val optionsCache = HashMap<String, List<String>>()
    private val initialized = kotlinx.coroutines.CompletableDeferred<Unit>()

    init {
        scope.launch {
            try {
                initialize()
            } finally {
                initialized.complete(Unit)
            }
        }
    }

    suspend fun awaitInitialized() {
        initialized.await()
    }

    suspend fun reconcileNow() {
        initialized.await()
        reconcile()
        publishActiveJobs()
    }

    private suspend fun initialize() {
        _savedServers.value = store.savedServers()
        paused = store.loadQueuePaused()
        _queuePaused.value = paused
        val saved = store.loadConnection()
        if (saved != null) {
            val secret = credentials.load(saved.baseUrl, saved.username).orEmpty()
            client = runCatching {
                clientFor(saved.baseUrl, saved.username, secret)
            }.getOrNull()
            _connection.value = if (client != null) saved else null
        }
        val currentId = store.currentWorkflowId()
        if (currentId != null) {
            store.loadWorkflow(currentId)?.let { workflow ->
                _selected.value = ensureSamplingDefaults(workflow)
            }
        }
        seedBuiltins()
        if (_selected.value == null) {
            store.currentWorkflowId()?.let { id ->
                store.loadWorkflow(id)?.let { _selected.value = ensureSamplingDefaults(it) }
            }
        }
        refreshWorkflows()
        refreshGallery()
        publishActiveJobs()
        // A job may still be queued/running on the desktop; reattach without resubmitting.
        reconcile()
        publishActiveJobs()
        ensureDispatcher()
    }

    private suspend fun ensureSamplingDefaults(workflow: ComfyWorkflow): ComfyWorkflow {
        if (workflow.samplingDefaults != null) return workflow
        val updated = workflow.copy(samplingDefaults = workflow.definition.snapshotSampling())
        store.saveWorkflow(updated)
        return updated
    }

    private suspend fun seedBuiltins() {
        for (template in BuiltinTemplates) {
            val raw = store.readBuiltinTemplate(template.asset) ?: continue
            val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: continue
            val existing = store.loadWorkflow(template.id)
            if (existing != null && (!existing.builtin || existing.templateVersion >= template.version)) continue
            val definition = runCatching { inferWorkflow(root) }.getOrNull() ?: continue
            val now = System.currentTimeMillis()
            store.saveWorkflow(
                ComfyWorkflow(
                    id = template.id,
                    name = template.name,
                    apiJson = root,
                    definition = definition,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    samplingDefaults = definition.snapshotSampling(),
                    builtin = true,
                    templateVersion = template.version,
                    tintIndex = existing?.tintIndex ?: -1,
                ),
            )
        }
        val builtinIds = BuiltinTemplates.map { it.id }.toSet()
        for (stale in store.listWorkflows().filter { it.builtin && it.id !in builtinIds }) {
            store.deleteWorkflow(stale.id)
            if (_selected.value?.id == stale.id) _selected.value = null
        }
        // Seeding rewrites the file on disk; the in-memory copy loaded earlier
        // would otherwise keep the previous template's name and nodes.
        val selectedId = _selected.value?.id
        if (selectedId != null && selectedId in builtinIds) {
            store.loadWorkflow(selectedId)?.let { _selected.value = it }
        }
        if (!store.builtinSeeded()) {
            store.markBuiltinSeeded()
            if (store.currentWorkflowId() == null) {
                BuiltinTemplates.firstOrNull()?.let { store.setCurrentWorkflowId(it.id) }
            }
        }
    }

    // ---------------------------------------------------------------- connection

    suspend fun setConnection(
        rawBaseUrl: String,
        name: String? = null,
        username: String = "",
        password: String = "",
        bearerToken: String = "",
    ): Result<Unit> = resultOf {
        val normalized = ComfyUrls.normalize(rawBaseUrl)
            ?: error("地址格式不正确，请填写 http:// 主机:端口")
        val user = username.trim()
        val secret = bearerToken.takeIf { it.isNotBlank() } ?: password
        val candidate = clientFor(normalized, user, secret)
        candidate.systemStats()
        val now = System.currentTimeMillis()
        val connection = ComfyConnection(
            baseUrl = normalized,
            name = name?.takeIf { it.isNotBlank() } ?: hostOf(normalized),
            username = user,
            lastUsedAt = now,
        )
        store.saveConnection(connection)
        store.saveServer(
            ComfySavedServer(
                baseUrl = normalized,
                name = connection.name,
                username = user,
                lastUsedAt = now,
            ),
        )
        _savedServers.value = store.savedServers()
        credentials.save(normalized, user, secret)
        cancelWatchers()
        _activeJobs.value = emptyList()
        _progressByPrompt.value = emptyMap()
        client = candidate
        _connection.value = connection
        reconcile()
        ensureDispatcher()
    }

    /** Validates credentials/address without replacing the active connection. */
    suspend fun testServer(
        rawBaseUrl: String,
        username: String = "",
        password: String = "",
    ): Result<Long> = resultOf {
        val normalized = ComfyUrls.normalize(rawBaseUrl)
            ?: error("地址格式不正确，请填写 http:// 主机:端口")
        val started = System.nanoTime()
        ComfyUiClient(normalized, username.trim(), password).systemStats()
        ((System.nanoTime() - started) / 1_000_000).coerceAtLeast(1)
    }

    fun savedPassword(server: ComfySavedServer): String =
        credentials.load(server.baseUrl, server.username).orEmpty()

    suspend fun connectSaved(server: ComfySavedServer): Result<Unit> =
        setConnection(server.baseUrl, server.name, server.username, savedPassword(server))

    fun removeSaved(server: ComfySavedServer) {
        credentials.remove(server.baseUrl, server.username)
        store.removeServer(server.baseUrl)
        _savedServers.value = store.savedServers()
    }

    suspend fun clearConnection() {
        cancelWatchers()
        _activeJobs.value = emptyList()
        _progressByPrompt.value = emptyMap()
        client = null
        _connection.value = null
        store.clearConnection()
    }

    suspend fun testConnection(): Result<Unit> = resultOf {
        val client = client ?: error("请先连接 ComfyUI")
        client.systemStats()
    }

    /**
     * Deletes every local job and downloaded result. Refused while a job is
     * active so the UI cannot silently orphan the watcher.
     */

    /** Deletes selected result files; empty jobs disappear from the gallery. */
    suspend fun deleteGalleryItems(paths: Set<String>): Result<Unit> = resultOf {
        if (paths.isEmpty()) return@resultOf
        val updating = _activeJobs.value.any { job ->
            job.results.any { it.localPath in paths }
        }
        if (updating) {
            error("当前任务的结果正在更新，请先结束任务")
        }
        for (job in store.listJobs()) {
            val removed = job.results.filter { it.localPath in paths }
            if (removed.isEmpty()) continue
            removed.forEach { result -> runCatching { File(result.localPath).delete() } }
            val remaining = job.results.filterNot { it.localPath in paths }
            if (remaining.isEmpty()) {
                store.removeJob(job.id)
            } else {
                store.replaceResults(job.id, remaining)
            }
        }
        refreshGallery()
    }

    suspend fun clearGallery(): Result<Unit> = resultOf {
        if (_activeJobs.value.isNotEmpty()) error("请先取消正在运行的任务")
        cancelWatchers()
        store.clearJobs()
        _gallery.value = emptyList()
        _activeJobs.value = emptyList()
        _progressByPrompt.value = emptyMap()
    }

    // ----------------------------------------------------------------- workflows

    suspend fun importWorkflow(bytes: ByteArray, filename: String): Result<ComfyWorkflow> = resultOf {
        require(bytes.isNotEmpty()) { "工作流文件为空" }
        val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF").trim()
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
            ?: error("工作流不是有效的 JSON")
        val definition = inferWorkflow(root)
        val now = System.currentTimeMillis()
        val name = filename
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "未命名工作流" }
        val workflow = ComfyWorkflow(
            id = UUID.randomUUID().toString(),
            name = name,
            apiJson = root,
            definition = definition,
            createdAt = now,
            updatedAt = now,
            samplingDefaults = definition.snapshotSampling(),
        )
        store.saveWorkflow(workflow)
        store.setCurrentWorkflowId(workflow.id)
        _selected.value = workflow
        refreshWorkflows()
        workflow
    }

    suspend fun select(id: String): Result<ComfyWorkflow> = resultOf {
        val workflow = store.loadWorkflow(id) ?: error("工作流不存在")
        val migrated = ensureSamplingDefaults(workflow)
        store.setCurrentWorkflowId(id)
        _selected.value = migrated
        migrated
    }

    suspend fun delete(id: String): Result<Unit> = resultOf {
        store.deleteWorkflow(id)
        if (_selected.value?.id == id) _selected.value = null
        refreshWorkflows()
    }

    suspend fun rename(id: String, name: String): Result<ComfyWorkflow> = resultOf {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "名称不能为空" }
        val workflow = store.loadWorkflow(id) ?: error("工作流不存在")
        val updated = workflow.copy(name = trimmed, updatedAt = System.currentTimeMillis())
        store.saveWorkflow(updated)
        if (_selected.value?.id == id) _selected.value = updated
        refreshWorkflows()
        updated
    }

    suspend fun setTint(id: String, index: Int): Result<ComfyWorkflow> = resultOf {
        val workflow = store.loadWorkflow(id) ?: error("工作流不存在")
        val updated = workflow.copy(tintIndex = index)
        store.saveWorkflow(updated)
        if (_selected.value?.id == id) _selected.value = updated
        refreshWorkflows()
        updated
    }

    suspend fun duplicate(id: String): Result<ComfyWorkflow> = resultOf {
        val workflow = store.loadWorkflow(id) ?: error("工作流不存在")
        val copy = workflow.duplicateCopy(
            id = UUID.randomUUID().toString(),
            name = "${workflow.name} 副本",
            now = System.currentTimeMillis(),
        )
        store.saveWorkflow(copy)
        refreshWorkflows()
        copy
    }

    suspend fun exportWorkflow(id: String): Result<String> = resultOf {
        val workflow = store.loadWorkflow(id) ?: error("工作流不存在")
        workflow.apiJson.toString()
    }

    suspend fun restoreBuiltin(id: String): Result<ComfyWorkflow> = resultOf {
        val template = BuiltinTemplates.firstOrNull { it.id == id }
            ?: error("不是内置工作流")
        val raw = store.readBuiltinTemplate(template.asset) ?: error("内置模板缺失")
        val root = runCatching { json.parseToJsonElement(raw) as? JsonObject }.getOrNull()
            ?: error("内置模板格式错误")
        val definition = inferWorkflow(root)
        val now = System.currentTimeMillis()
        val workflow = ComfyWorkflow(
            id = id,
            name = template.name,
            apiJson = root,
            definition = definition,
            createdAt = now,
            updatedAt = now,
            samplingDefaults = definition.snapshotSampling(),
            builtin = true,
            templateVersion = template.version,
        )
        store.saveWorkflow(workflow)
        refreshWorkflows()
        workflow
    }

    /**
     * Persists an edited workflow (model choices, generic values) and keeps the
     * current selection in sync. The caller owns the API JSON edit; this only
     * timestamps and saves it.
     */
    suspend fun updateWorkflow(workflow: ComfyWorkflow): Result<ComfyWorkflow> = resultOf {
        val updated = workflow.copy(updatedAt = System.currentTimeMillis())
        store.saveWorkflow(updated)
        if (_selected.value?.id == updated.id) _selected.value = updated
        refreshWorkflows()
        updated
    }

    /** Combo options for a model/LoRA/sampler input; empty when unavailable. */
    suspend fun objectInfoOptions(classType: String, inputName: String): List<String> {
        val key = "$classType/$inputName"
        synchronized(optionsCache) { optionsCache[key] }?.let { return it }
        val client = client ?: return emptyList()
        val info = runCatching { client.objectInfo(classType) }.getOrNull() ?: return emptyList()
        val options = extractInputOptions(info, classType, inputName)
        if (options.isNotEmpty()) synchronized(optionsCache) { optionsCache[key] = options }
        return options
    }

    // ------------------------------------------------------------------ generation

    suspend fun submit(workflow: ComfyWorkflow, draft: WorkflowDraft): Result<ComfyJob> = resultOf {
        submitMutex.withLock {
            val now = System.currentTimeMillis()
            val jobId = UUID.randomUUID().toString()
            val pendingImages = draft.imageSources.mapNotNull { (nodeId, source) ->
                val extension = source.name.substringAfterLast('.', "png").ifBlank { "png" }
                val pending = ComfyPendingImage(
                    nodeId = nodeId,
                    fileName = "ref-$nodeId.$extension",
                    mime = source.mime,
                    sourceName = source.name,
                )
                store.savePendingImage(jobId, pending, source)
            }
            val pendingDraft = ComfyPendingDraft(
                prompt = draft.prompt,
                negative = draft.negative,
                width = draft.width,
                height = draft.height,
                batch = draft.batch,
                seed = draft.seed,
                steps = draft.steps,
                cfg = draft.cfg,
                sampler = draft.sampler,
                scheduler = draft.scheduler,
                models = draft.models,
                loras = draft.loras,
                extra = draft.extra,
                images = pendingImages,
            )
            val job = ComfyJob(
                id = jobId,
                promptId = "",
                workflowId = workflow.id,
                workflowName = workflow.name,
                status = ComfyJobStatus.LocalQueued,
                createdAt = now,
                updatedAt = now,
                promptJson = JsonObject(emptyMap()),
                pendingDraft = pendingDraft,
            )
            jobMutex.withLock { store.upsertJob(job) }
            refreshGallery()
            publishActiveJobs()
            ensureDispatcher()
            job
        }
    }

    fun pauseQueue() {
        paused = true
        _queuePaused.value = true
        store.saveQueuePaused(true)
    }

    fun resumeQueue() {
        paused = false
        _queuePaused.value = false
        store.saveQueuePaused(false)
        ensureDispatcher()
    }

    suspend fun cancelJob(jobId: String): Result<Unit> = resultOf {
        val current = store.getJob(jobId) ?: error("任务不存在")
        if (!current.status.isActive) error("任务已结束")
        if (current.status != ComfyJobStatus.LocalQueued) {
            val client = client ?: error("请先连接 ComfyUI")
            runCatching { client.deleteQueued(current.promptId) }
            val running = runCatching {
                current.promptId in queuePromptIds(client.queue(), "queue_running")
            }.getOrDefault(current.status == ComfyJobStatus.Running)
            if (running) runCatching { client.interrupt() }
        }
        markCancelled(current)
    }

    suspend fun cancel(): Result<Unit> = resultOf {
        val current = store.listJobs().firstOrNull { it.status.isActive }
            ?: error("没有正在运行的任务")
        cancelJob(current.id).getOrThrow()
    }

    /** Clears every pending prompt on the ComfyUI server, including other clients. */
    suspend fun clearServerQueue(): Result<Unit> = resultOf {
        val client = client ?: error("请先连接 ComfyUI")
        client.clearQueue()
    }

    private fun clientFor(baseUrl: String, username: String, secret: String): ComfyUiClient =
        if (baseUrl.contains("/api/comfy/proxy")) {
            ComfyUiClient(baseUrl, bearerToken = secret)
        } else {
            ComfyUiClient(baseUrl, username, secret)
        }

    private fun ensureDispatcher() {
        if (dispatcher?.isActive != true) {
            dispatcher = scope.launch { dispatchLoop() }
        }
    }

    private suspend fun dispatchLoop() {
        while (currentCoroutineContext().isActive) {
            delay(250)
            if (paused || client == null) continue
            val ready = ComfyQueuePolicy.readyJobs(
                jobs = store.listJobs(),
                maxInFlight = ComfyQueuePolicy.DEFAULT_MAX_IN_FLIGHT,
                paused = paused,
            )
            for (job in ready) {
                dispatchJob(job)
            }
        }
    }

    private suspend fun dispatchJob(localJob: ComfyJob) {
        val client = client ?: return
        val reserved = localJob.copy(
            status = ComfyJobStatus.Queued,
            updatedAt = System.currentTimeMillis(),
        )
        jobMutex.withLock { store.upsertJob(reserved) }
        refreshGallery()
        publishActiveJobs()
        try {
            val workflow = store.loadWorkflow(localJob.workflowId)
                ?: error("工作流不存在，无法提交任务")
            val pendingDraft = localJob.pendingDraft ?: error("本地队列任务数据丢失")
            val restoredImages = pendingDraft.images.mapNotNull { image ->
                store.loadPendingImage(localJob.id, image)?.let { source -> image.nodeId to source }
            }.toMap()
            val draft = pendingDraft.toWorkflowDraft { image -> restoredImages[image.nodeId] }
            if (pendingDraft.images.isNotEmpty() && draft.imageSources.size != pendingDraft.images.size) {
                error("本地参考图文件缺失，请重新提交任务")
            }
            val uploaded = LinkedHashMap<String, String>()
            for ((nodeId, source) in draft.imageSources) {
                uploaded[nodeId] = client
                    .uploadImage(source.bytes, source.mime, uploadName(source))
                    .name
            }
            val prompt = buildPrompt(workflow, draft.copy(images = uploaded, imageSources = emptyMap()))
            val result = client.submitPrompt(prompt, store.clientId())
            val updated = reserved.copy(
                promptId = result.promptId,
                promptJson = prompt,
                updatedAt = System.currentTimeMillis(),
            )
            jobMutex.withLock { store.upsertJob(updated) }
            store.clearPending(localJob.id)
            refreshGallery()
            publishActiveJobs()
            startWatcher(updated)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            failJob(localJob.id, error.message ?: "提交失败")
        }
    }

    /**
     * Reattaches to jobs that survived a restart. Never calls `/prompt`: a job
     * found in the queue is only watched, one found in history is finalized, and
     * anything else is marked failed.
     */
    private suspend fun reconcile() {
        val client = client ?: return
        val active = store.listJobs().filter {
            it.status == ComfyJobStatus.Queued || it.status == ComfyJobStatus.Running
        }
        if (active.isEmpty()) return
        val queue = runCatching { client.queue() }.getOrNull()
        if (queue == null) {
            active.forEach { job ->
                if (watchers[job.id]?.isActive != true) startWatcher(job)
            }
            return
        }
        val running = queuePromptIds(queue, "queue_running").toSet()
        val pending = queuePromptIds(queue, "queue_pending").toSet()
        for (job in active.sortedByDescending { it.updatedAt }) {
            val status = when {
                job.promptId in running -> ComfyJobStatus.Running
                job.promptId in pending -> ComfyJobStatus.Queued
                else -> null
            }
            if (status == null) {
                val entry = runCatching { client.historyEntry(job.promptId) }.getOrNull()
                if (entry != null) {
                    finishFromHistory(job.id, job.promptId, entry)
                } else {
                    failJob(job.id, "任务已不在 ComfyUI 队列或历史中")
                }
                continue
            }
            val updated = job.copy(status = status, updatedAt = System.currentTimeMillis())
            jobMutex.withLock { store.upsertJob(updated) }
            refreshGallery()
            publishActiveJobs()
            if (watchers[job.id]?.isActive != true) startWatcher(updated)
        }
        refreshGallery()
    }

    private fun startWatcher(job: ComfyJob) {
        watchers[job.id]?.cancel()
        val watcherJob = scope.launch {
            try {
                watchLoop(job.id, job.promptId)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                runCatching { failJob(job.id, error.message ?: "生成失败") }
            } finally {
                watchers.remove(job.id)
            }
        }
        watchers[job.id] = watcherJob
    }

    private fun cancelWatchers() {
        watchers.values.forEach { it.cancel() }
        watchers.clear()
    }

    private class WsState {
        @Volatile var started = false
        @Volatile var done = false
        @Volatile var error: String? = null
    }

    private suspend fun watchLoop(jobId: String, promptId: String) {
        val client = client ?: return
        val state = WsState()
        val wsJob = if (!client.supportsWebSocket) null else scope.launch {
            var waitMs = 0L
            while (currentCoroutineContext().isActive) {
                if (waitMs > 0) delay(waitMs)
                waitMs = 2_000L
                try {
                    client.events(store.clientId()).collect { event ->
                        when (event) {
                            is ComfyEvent.ExecutionStart ->
                                if (event.promptId == promptId) state.started = true
                            is ComfyEvent.Executing -> if (event.promptId == promptId) {
                                if (event.node == null) state.done = true else state.started = true
                            }
                            is ComfyEvent.Progress ->
                                if (event.promptId == promptId) {
                                    state.started = true
                                    if (event.max > 0) {
                                        _progressByPrompt.value = _progressByPrompt.value + (
                                            promptId to ComfyProgress(
                                                value = event.value.coerceIn(0, event.max),
                                                max = event.max,
                                                node = event.node,
                                            )
                                            )
                                    }
                                }
                            is ComfyEvent.Executed ->
                                if (event.promptId == promptId) state.started = true
                            is ComfyEvent.ExecutionCached ->
                                if (event.promptId == promptId) state.started = true
                            is ComfyEvent.ExecutionSuccess ->
                                if (event.promptId == promptId) state.done = true
                            is ComfyEvent.ExecutionError ->
                                if (event.promptId == promptId) state.error = eventErrorMessage(event)
                            is ComfyEvent.Status -> Unit
                        }
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    // Reconnect until the watcher itself is cancelled.
                }
            }
        }
        try {
            var absentChecks = 0
            while (currentCoroutineContext().isActive) {
                state.error?.let { message ->
                    failJob(jobId, message)
                    return
                }
                if (state.done) {
                    val entry = fetchHistory(client, promptId)
                    if (entry != null) {
                        finishFromHistory(jobId, promptId, entry)
                    } else {
                        failJob(jobId, "生成已结束，但未找到结果")
                    }
                    return
                }
                val queue = runCatching { client.queue() }.getOrNull()
                if (queue == null) {
                    // Offline: keep waiting; the job may still be running on the desktop.
                    delay(POLL_MS)
                    continue
                }
                val running = promptId in queuePromptIds(queue, "queue_running")
                val pending = promptId in queuePromptIds(queue, "queue_pending")
                when {
                    running -> {
                        absentChecks = 0
                        updateStatus(jobId, promptId, ComfyJobStatus.Running)
                    }
                    pending -> {
                        absentChecks = 0
                        updateStatus(jobId, promptId, ComfyJobStatus.Queued)
                    }
                    else -> {
                        val entry = runCatching { client.historyEntry(promptId) }.getOrNull()
                        if (entry != null) {
                            finishFromHistory(jobId, promptId, entry)
                            return
                        }
                        absentChecks += 1
                        if (absentChecks >= ABSENT_CHECKS) {
                            failJob(
                                jobId,
                                if (state.started) {
                                    "任务已中断，未生成结果"
                                } else {
                                    "任务未进入队列，可能已被取消"
                                },
                            )
                            return
                        }
                    }
                }
                delay(POLL_MS)
            }
        } finally {
            wsJob?.cancel()
        }
    }

    private suspend fun fetchHistory(client: ComfyUiClient, promptId: String): JsonObject? {
        repeat(10) {
            runCatching { client.historyEntry(promptId) }.getOrNull()?.let { return it }
            delay(500)
        }
        return null
    }

    private suspend fun updateStatus(jobId: String, promptId: String, status: ComfyJobStatus) {
        val current = store.getJob(jobId) ?: return
        if (!current.status.isActive || current.status == status) return
        val updated = current.copy(status = status, updatedAt = System.currentTimeMillis())
        jobMutex.withLock { store.upsertJob(updated) }
        refreshGallery()
        publishActiveJobs()
    }

    private suspend fun markCancelled(job: ComfyJob) {
        val updated = job.copy(
            status = ComfyJobStatus.Cancelled,
            updatedAt = System.currentTimeMillis(),
        )
        jobMutex.withLock { store.upsertJob(updated) }
        _progressByPrompt.value = _progressByPrompt.value - job.promptId
        store.clearPending(job.id)
        refreshGallery()
        publishActiveJobs()
        watchers.remove(job.id)?.cancel()
    }

    private suspend fun failJob(jobId: String, message: String) {
        val job = store.getJob(jobId) ?: return
        if (!job.status.isActive) return
        val updated = job.copy(
            status = ComfyJobStatus.Error,
            error = message,
            updatedAt = System.currentTimeMillis(),
        )
        jobMutex.withLock { store.upsertJob(updated) }
        _progressByPrompt.value = _progressByPrompt.value - job.promptId
        store.clearPending(jobId)
        refreshGallery()
        publishActiveJobs()
        watchers.remove(jobId)?.cancel()
    }

    private suspend fun finishFromHistory(jobId: String, promptId: String, entry: JsonObject) {
        val job = store.getJob(jobId) ?: return
        if (!job.status.isActive) return
        val error = historyError(entry)
        val outputs = (entry["outputs"] as? JsonObject) ?: JsonObject(emptyMap())
        val files = collectOutputFiles(outputs)
        val results = mutableListOf<ComfyResult>()
        val client = client
        if (error == null && client != null) {
            for (file in files) {
                runCatching {
                    val bytes = client.view(file.filename, file.subfolder, file.type)
                    val saved = store.saveResultFile(jobId, file.filename, bytes)
                    results += ComfyResult(
                        filename = file.filename,
                        subfolder = file.subfolder,
                        type = file.type,
                        localPath = saved.absolutePath,
                        mime = mimeFor(file.filename),
                    )
                }
            }
        }
        val downloadFailed = error == null && files.isNotEmpty() && results.isEmpty()
        val updated = job.copy(
            status = if (error == null && !downloadFailed) ComfyJobStatus.Done else ComfyJobStatus.Error,
            results = results,
            error = error ?: if (downloadFailed) "生成完成，但下载结果失败" else null,
            updatedAt = System.currentTimeMillis(),
        )
        jobMutex.withLock { store.upsertJob(updated) }
        _progressByPrompt.value = _progressByPrompt.value - promptId
        store.clearPending(jobId)
        refreshGallery()
        publishActiveJobs()
        watchers.remove(jobId)?.cancel()
    }

    private suspend fun publishActiveJobs() {
        _activeJobs.value = ComfyQueuePolicy.activeJobs(store.listJobs())
    }

    private fun historyError(entry: JsonObject): String? {
        val status = entry["status"] as? JsonObject ?: return null
        val statusStr = status["status_str"]?.jsonPrimitive?.contentOrNull
        if (statusStr != null && statusStr != "error") return null
        val messages = status["messages"] as? JsonArray
        if (messages != null) {
            for (item in messages) {
                val message = item as? JsonArray ?: continue
                if (message.firstOrNull()?.jsonPrimitive?.contentOrNull != "execution_error") continue
                val data = message.getOrNull(1) as? JsonObject
                val nodeType = data?.get("node_type")?.jsonPrimitive?.contentOrNull
                val detail = data?.get("exception_message")?.jsonPrimitive?.contentOrNull
                return buildString {
                    append("生成失败")
                    if (!nodeType.isNullOrBlank()) append("（$nodeType）")
                    if (!detail.isNullOrBlank()) append("：$detail")
                }
            }
        }
        return if (statusStr == "error") "生成失败" else null
    }

    private fun eventErrorMessage(event: ComfyEvent.ExecutionError): String = buildString {
        append("生成失败")
        val where = listOfNotNull(
            event.nodeType?.takeIf { it.isNotBlank() },
            event.nodeId?.takeIf { it.isNotBlank() }?.let { "节点 $it" },
        ).joinToString(" ")
        if (where.isNotBlank()) append("（$where）")
        event.message?.takeIf { it.isNotBlank() }?.let { append("：$it") }
    }

    // --------------------------------------------------------------------- state

    private suspend fun refreshWorkflows() {
        _workflows.value = store.listWorkflows()
        val selected = _selected.value
        if (selected != null && _workflows.value.none { it.id == selected.id }) {
            _selected.value = null
        }
    }

    private suspend fun refreshGallery() {
        _gallery.value = store.listJobs()
    }

    /** Stops background work; called when the process shuts down. */
    fun close() {
        dispatcher?.cancel()
        cancelWatchers()
        scope.cancel()
    }

    private fun uploadName(source: ComfyImageSource): String {
        val extension = source.name.substringAfterLast('.', "")
            .lowercase()
            .takeIf { it in IMAGE_EXTENSIONS }
            ?: when (source.mime.substringBefore(';').trim().lowercase()) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                "image/gif" -> "gif"
                "image/bmp" -> "bmp"
                else -> "jpg"
            }
        val token = UUID.randomUUID().toString().replace("-", "").take(12)
        return "aico_$token.$extension"
    }

    private fun hostOf(url: String): String =
        runCatching { URI(url).host }.getOrNull().orEmpty().ifBlank { url }

    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Result.failure(error)
        }

    private companion object {
        const val POLL_MS = 1_500L
        const val ABSENT_CHECKS = 5
        val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    }
}
