package com.aico.mobile.data.comfyui

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.io.File
import java.util.UUID

@Serializable
data class ComfyConnection(
    val baseUrl: String,
    val name: String = "",
    val username: String = "",
    val lastUsedAt: Long = 0,
)

@Serializable
data class ComfySavedServer(
    val baseUrl: String,
    val name: String = "",
    val username: String = "",
    val lastUsedAt: Long = 0,
)

@Serializable
data class ComfyWorkflowSummary(
    val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val hasPositive: Boolean = false,
    val hasNegative: Boolean = false,
    val imageCount: Int = 0,
    val builtin: Boolean = false,
    val tintIndex: Int = -1,
)

fun ComfyWorkflow.toSummary(): ComfyWorkflowSummary = ComfyWorkflowSummary(
    id = id,
    name = name,
    createdAt = createdAt,
    updatedAt = updatedAt,
    hasPositive = definition.positive != null,
    hasNegative = definition.negative != null,
    imageCount = definition.images.size,
    builtin = builtin,
    tintIndex = tintIndex,
)

@Serializable
enum class ComfyJobStatus {
    LocalQueued,
    Queued,
    Running,
    Done,
    Error,
    Cancelled;

    val isActive: Boolean get() = this == LocalQueued || this == Queued || this == Running
}

@Serializable
data class ComfyResult(
    val filename: String,
    val subfolder: String = "",
    val type: String = "output",
    val localPath: String = "",
    val mime: String = "image/png",
)

@Serializable
data class ComfyJob(
    val id: String,
    val promptId: String,
    val workflowId: String,
    val workflowName: String,
    val status: ComfyJobStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val promptJson: JsonObject = JsonObject(emptyMap()),
    val results: List<ComfyResult> = emptyList(),
    /** Chinese failure reason for the gallery card; null unless status is Error. */
    val error: String? = null,
    val pendingDraft: ComfyPendingDraft? = null,
)

/**
 * Local persistence for direct ComfyUI mode. Connections and the selected
 * workflow id live in SharedPreferences; workflows, jobs and downloaded results
 * are plain files under `filesDir/comfyui/` (no Room, no new dependencies).
 */
class ComfyUiStore(context: Context) {
    private val app = context.applicationContext
    private val connectionPrefs = app.getSharedPreferences("comfyui_connection", Context.MODE_PRIVATE)
    private val workspacePrefs = app.getSharedPreferences("comfyui_workspace", Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val root: File get() = File(app.filesDir, "comfyui")
    private val workflowsDir: File get() = File(root, "workflows")
    private val resultsDir: File get() = File(root, "results")
    private val pendingDir: File get() = File(root, "pending")
    private val jobsFile: File get() = File(root, "jobs.json")
    private val indexFile: File get() = File(workflowsDir, "index.json")

    // ---------------------------------------------------------------- connection

    fun loadConnection(): ComfyConnection? {
        val baseUrl = connectionPrefs.getString(KEY_BASE_URL, null)?.takeIf { it.isNotBlank() }
            ?: return null
        return ComfyConnection(
            baseUrl = baseUrl,
            name = connectionPrefs.getString(KEY_NAME, null).orEmpty(),
            username = connectionPrefs.getString(KEY_USERNAME, null).orEmpty(),
            lastUsedAt = connectionPrefs.getLong(KEY_LAST_USED, 0L),
        )
    }

    fun saveConnection(connection: ComfyConnection) {
        connectionPrefs.edit()
            .putString(KEY_BASE_URL, connection.baseUrl)
            .putString(KEY_NAME, connection.name)
            .putString(KEY_USERNAME, connection.username)
            .putLong(KEY_LAST_USED, connection.lastUsedAt)
            .apply()
    }

    fun clearConnection() {
        connectionPrefs.edit()
            .remove(KEY_BASE_URL)
            .remove(KEY_NAME)
            .remove(KEY_USERNAME)
            .remove(KEY_LAST_USED)
            .apply()
    }

    fun savedServers(): List<ComfySavedServer> {
        val raw = connectionPrefs.getString(KEY_SAVED_SERVERS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ComfySavedServer>>(raw) }
            .getOrDefault(emptyList())
    }

    /** Upserts by URL and keeps the list short and newest-first. */
    fun saveServer(server: ComfySavedServer) {
        val merged = (savedServers().filterNot { it.baseUrl == server.baseUrl } + server)
            .sortedByDescending { it.lastUsedAt }
            .take(MAX_SAVED_SERVERS)
        connectionPrefs.edit()
            .putString(KEY_SAVED_SERVERS, json.encodeToString(merged))
            .apply()
    }

    fun removeServer(baseUrl: String) {
        val remaining = savedServers().filterNot { it.baseUrl == baseUrl }
        connectionPrefs.edit()
            .putString(KEY_SAVED_SERVERS, json.encodeToString(remaining))
            .apply()
    }

    /** Stable id shared by every `/prompt` submission; lets a later WS reattach. */
    fun clientId(): String {
        val existing = connectionPrefs.getString(KEY_CLIENT_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = UUID.randomUUID().toString()
        connectionPrefs.edit().putString(KEY_CLIENT_ID, generated).apply()
        return generated
    }

    fun currentWorkflowId(): String? =
        workspacePrefs.getString(KEY_CURRENT_WORKFLOW, null)?.takeIf { it.isNotBlank() }

    fun setCurrentWorkflowId(id: String?) {
        workspacePrefs.edit().apply {
            if (id.isNullOrBlank()) remove(KEY_CURRENT_WORKFLOW) else putString(KEY_CURRENT_WORKFLOW, id)
        }.apply()
    }

    fun builtinSeeded(): Boolean = workspacePrefs.getBoolean(KEY_BUILTIN_SEEDED, false)

    fun markBuiltinSeeded() {
        workspacePrefs.edit().putBoolean(KEY_BUILTIN_SEEDED, true).apply()
    }

    fun readBuiltinTemplate(asset: String): String? = runCatching {
        app.assets.open("builtin_templates/$asset").bufferedReader().use { it.readText() }
    }.getOrNull()

    fun loadQueuePaused(): Boolean = workspacePrefs.getBoolean(KEY_QUEUE_PAUSED, false)

    fun saveQueuePaused(paused: Boolean) {
        workspacePrefs.edit().putBoolean(KEY_QUEUE_PAUSED, paused).apply()
    }

    suspend fun savePendingImage(jobId: String, image: ComfyPendingImage, source: ComfyImageSource): ComfyPendingImage =
        withContext(Dispatchers.IO) {
            val target = pendingImageFile(jobId, image.nodeId, image.fileName)
            ensureDir(target.parentFile ?: pendingDir)
            target.writeBytes(source.bytes)
            image
        }

    suspend fun loadPendingImage(jobId: String, image: ComfyPendingImage): ComfyImageSource? =
        withContext(Dispatchers.IO) {
            val file = pendingImageFile(jobId, image.nodeId, image.fileName)
            if (!file.exists()) return@withContext null
            ComfyImageSource(file.readBytes(), image.mime, image.sourceName.ifBlank { image.fileName })
        }

    suspend fun clearPending(jobId: String) = withContext(Dispatchers.IO) {
        File(pendingDir, safeId(jobId)).deleteRecursively()
    }

    private fun pendingImageFile(jobId: String, nodeId: String, fileName: String): File {
        val safeNode = safeId(nodeId)
        val safeName = safeFilename(fileName)
        return File(File(pendingDir, safeId(jobId)), "$safeNode-$safeName")
    }

    // ----------------------------------------------------------------- workflows

    suspend fun listWorkflows(): List<ComfyWorkflowSummary> = withContext(Dispatchers.IO) {
        val indexed = readIndex()
        if (indexed != null) {
            val existing = indexed.filter { File(workflowsDir, "${it.id}.json").exists() }
            return@withContext existing.sortedByDescending { it.updatedAt }
        }
        // Rebuild a missing/corrupt index from the workflow files themselves.
        val rebuilt = workflowFiles().mapNotNull { file -> readWorkflowFile(file)?.toSummary() }
        writeIndex(rebuilt)
        rebuilt.sortedByDescending { it.updatedAt }
    }

    suspend fun loadWorkflow(id: String): ComfyWorkflow? = withContext(Dispatchers.IO) {
        val file = File(workflowsDir, "${safeId(id)}.json")
        if (!file.exists()) return@withContext null
        readWorkflowFile(file)
    }

    suspend fun saveWorkflow(workflow: ComfyWorkflow) = withContext(Dispatchers.IO) {
        ensureDir(workflowsDir)
        writeAtomic(File(workflowsDir, "${safeId(workflow.id)}.json"), json.encodeToString(workflow))
        val current = readIndex()
            ?: workflowFiles().mapNotNull { file -> readWorkflowFile(file)?.toSummary() }
        writeIndex(current.filterNot { it.id == workflow.id } + workflow.toSummary())
    }

    suspend fun deleteWorkflow(id: String) = withContext(Dispatchers.IO) {
        File(workflowsDir, "${safeId(id)}.json").delete()
        val summaries = readIndex().orEmpty().filterNot { it.id == id }
        writeIndex(summaries)
        if (currentWorkflowId() == id) setCurrentWorkflowId(null)
    }

    // ----------------------------------------------------------------------- jobs

    suspend fun listJobs(): List<ComfyJob> = withContext(Dispatchers.IO) {
        readJobs().sortedByDescending { it.createdAt }
    }

    suspend fun getJob(id: String): ComfyJob? = withContext(Dispatchers.IO) {
        readJobs().firstOrNull { it.id == id }
    }

    suspend fun upsertJob(job: ComfyJob) = withContext(Dispatchers.IO) {
        val jobs = readJobs().filterNot { it.id == job.id } + job
        writeJobs(jobs)
    }

    suspend fun replaceResults(id: String, results: List<ComfyResult>) = withContext(Dispatchers.IO) {
        val jobs = readJobs()
        val existing = jobs.firstOrNull { it.id == id } ?: return@withContext
        writeJobs(jobs.filterNot { it.id == id } + existing.copy(results = results))
    }

    suspend fun removeJob(id: String) = withContext(Dispatchers.IO) {
        writeJobs(readJobs().filterNot { it.id == id })
        File(resultsDir, safeId(id)).deleteRecursively()
        File(pendingDir, safeId(id)).deleteRecursively()
    }

    suspend fun clearJobs() = withContext(Dispatchers.IO) {
        writeJobs(emptyList())
        resultsDir.deleteRecursively()
        pendingDir.deleteRecursively()
    }

    /** Destination for one downloaded output; per-job folders avoid collisions. */
    fun resultFile(jobId: String, filename: String): File =
        File(File(resultsDir, safeId(jobId)), safeFilename(filename))

    suspend fun saveResultFile(jobId: String, filename: String, bytes: ByteArray): File =
        withContext(Dispatchers.IO) {
            val target = resultFile(jobId, filename)
            ensureDir(target.parentFile ?: resultsDir)
            val temp = File(target.parentFile, "${target.name}.tmp")
            temp.writeBytes(bytes)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                target.writeBytes(bytes)
                temp.delete()
            }
            target
        }

    // ----------------------------------------------------------------- internals

    private fun readIndex(): List<ComfyWorkflowSummary>? {
        if (!indexFile.exists()) return null
        return runCatching { json.decodeFromString<List<ComfyWorkflowSummary>>(indexFile.readText()) }
            .getOrNull()
    }

    private fun writeIndex(summaries: List<ComfyWorkflowSummary>) {
        ensureDir(workflowsDir)
        writeAtomic(indexFile, json.encodeToString(summaries.sortedByDescending { it.updatedAt }))
    }

    private fun workflowFiles(): List<File> =
        workflowsDir.listFiles { file -> file.isFile && file.name.endsWith(".json") && file.name != "index.json" }
            ?.toList()
            .orEmpty()

    private fun readWorkflowFile(file: File): ComfyWorkflow? =
        runCatching { json.decodeFromString<ComfyWorkflow>(file.readText()) }.getOrNull()

    private fun readJobs(): List<ComfyJob> {
        if (!jobsFile.exists()) return emptyList()
        return runCatching { json.decodeFromString<List<ComfyJob>>(jobsFile.readText()) }
            .getOrDefault(emptyList())
    }

    private fun writeJobs(jobs: List<ComfyJob>) {
        ensureDir(root)
        writeAtomic(jobsFile, json.encodeToString(jobs.sortedByDescending { it.createdAt }))
    }

    /** Write to a sibling temp file first, then rename, so a crash never leaves half a JSON. */
    private fun writeAtomic(target: File, text: String) {
        ensureDir(target.parentFile ?: root)
        val temp = File(target.parentFile, "${target.name}.tmp")
        temp.writeText(text)
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            target.writeText(text)
            temp.delete()
        }
    }

    private fun ensureDir(dir: File) {
        if (!dir.exists()) dir.mkdirs()
    }

    private fun safeId(id: String): String =
        id.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "item" }

    private fun safeFilename(name: String): String =
        name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { "result" }

    private companion object {
        const val KEY_BASE_URL = "baseUrl"
        const val KEY_NAME = "name"
        const val KEY_USERNAME = "username"
        const val KEY_LAST_USED = "lastUsedAt"
        const val KEY_SAVED_SERVERS = "savedServers"
        const val KEY_CLIENT_ID = "clientId"
        const val KEY_CURRENT_WORKFLOW = "currentWorkflowId"
        const val KEY_BUILTIN_SEEDED = "builtinSeeded"
        const val KEY_QUEUE_PAUSED = "queuePaused"
        const val MAX_SAVED_SERVERS = 8
    }
}
