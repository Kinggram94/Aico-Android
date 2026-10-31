package com.aico.mobile.ui.redesign

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyConnection
import com.aico.mobile.data.comfyui.ComfyImageSource
import com.aico.mobile.data.comfyui.ComfySavedServer
import com.aico.mobile.data.comfyui.ComfyWorkflow
import com.aico.mobile.data.comfyui.ComfyWorkflowSummary
import com.aico.mobile.data.comfyui.ComfyJob
import com.aico.mobile.data.comfyui.ComfyProgress
import com.aico.mobile.data.comfyui.FieldKind
import com.aico.mobile.data.comfyui.LanScanResult
import com.aico.mobile.data.comfyui.LoraSetting
import com.aico.mobile.data.comfyui.PromptEntry
import com.aico.mobile.data.comfyui.PromptLibraryStore
import com.aico.mobile.data.comfyui.WorkflowDraft
import com.aico.mobile.data.comfyui.discoverComfyServers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull

data class ComfyEditorState(
    val workflowId: String? = null,
    val prompt: String = "",
    val negative: String = "",
    val width: Int? = null,
    val height: Int? = null,
    val batch: Int? = null,
    val seed: Long? = null,
    val steps: Int? = null,
    val cfg: Double? = null,
    val sampler: String? = null,
    val scheduler: String? = null,
    val models: Map<String, String> = emptyMap(),
    val loras: Map<String, LoraSetting> = emptyMap(),
    val images: Map<String, ComfyImageSource> = emptyMap(),
    val extra: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
)

data class ComfyOptionState(
    val options: Map<String, List<String>> = emptyMap(),
    val loading: Boolean = false,
)

class ComfyRealViewModel(
    private val graph: AppGraph,
) : ViewModel() {
    private val repository = graph.comfy
    private val promptStore = PromptLibraryStore(graph.appContext())

    val connection: StateFlow<ComfyConnection?> = repository.connection
    val savedServers: StateFlow<List<ComfySavedServer>> = repository.savedServers
    val workflows: StateFlow<List<ComfyWorkflowSummary>> = repository.workflows
    val selected: StateFlow<ComfyWorkflow?> = repository.selected
    val jobs: StateFlow<List<ComfyJob>> = repository.gallery
    val activeJobs: StateFlow<List<ComfyJob>> = repository.activeJobs
    val activeJob: StateFlow<ComfyJob?> = repository.activeJob
    val progressByPrompt: StateFlow<Map<String, ComfyProgress>> = repository.progressByPrompt
    val progress: StateFlow<ComfyProgress?> = repository.progress
    val queuePaused: StateFlow<Boolean> = repository.queuePaused

    private val _editor = MutableStateFlow(ComfyEditorState())
    val editor: StateFlow<ComfyEditorState> = _editor.asStateFlow()

    private val _options = MutableStateFlow(ComfyOptionState())
    val options: StateFlow<ComfyOptionState> = _options.asStateFlow()

    private val _discovered = MutableStateFlow<List<String>>(emptyList())
    val discovered: StateFlow<List<String>> = _discovered.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _prompts = MutableStateFlow(promptStore.list())
    val prompts: StateFlow<List<PromptEntry>> = _prompts.asStateFlow()

    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice.asStateFlow()

    init {
        viewModelScope.launch {
            repository.selected.collect { workflow ->
                if (workflow?.id != _editor.value.workflowId) {
                    resetEditor(workflow)
                    loadOptions(workflow)
                }
            }
        }
        viewModelScope.launch {
            repository.connection.collect { connection ->
                if (connection != null) {
                    loadOptions(repository.selected.value)
                }
            }
        }
    }

    fun setNotice(message: String?) {
        _notice.value = message
    }

    fun testServer(url: String, username: String, password: String) {
        viewModelScope.launch {
            repository.testServer(url, username, password)
                .onSuccess { latency -> _notice.value = "连接成功 · $latency ms" }
                .onFailure { _notice.value = it.message ?: "连接失败" }
        }
    }

    fun connect(url: String, name: String? = null, username: String = "", password: String = "") {
        viewModelScope.launch {
            repository.setConnection(url, name, username, password)
                .onSuccess { _notice.value = "已连接 ${connection.value?.name.orEmpty()}" }
                .onFailure { _notice.value = it.message ?: "连接失败" }
        }
    }

    fun connectSaved(server: ComfySavedServer) {
        viewModelScope.launch {
            repository.connectSaved(server)
                .onSuccess { _notice.value = "已连接 ${server.name}" }
                .onFailure { _notice.value = it.message ?: "连接失败" }
        }
    }

    fun removeSaved(server: ComfySavedServer) {
        repository.removeSaved(server)
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.clearConnection()
            _notice.value = "已断开 ComfyUI"
        }
    }

    fun scanLan() {
        if (_scanning.value) return
        viewModelScope.launch {
            _scanning.value = true
            discoverComfyServers(graph.appContext())
                .onSuccess { result: LanScanResult ->
                    _discovered.value = result.urls
                    _notice.value = if (result.urls.isEmpty()) {
                        "未在当前局域网找到 ComfyUI"
                    } else {
                        "找到 ${result.urls.size} 台 ComfyUI"
                    }
                }
                .onFailure { _notice.value = it.message ?: "局域网扫描失败" }
            _scanning.value = false
        }
    }

    fun importWorkflow(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val bytes = graph.appContext().contentResolver.openInputStream(uri)
                    ?.use { it.readBytes() }
                    ?: error("无法读取工作流文件")
                repository.importWorkflow(bytes, uri.lastPathSegment ?: "workflow.json")
            }.onSuccess { result ->
                result.onSuccess { workflow -> _notice.value = "已导入 ${workflow.name}" }
                    .onFailure { _notice.value = it.message ?: "导入失败" }
            }.onFailure { _notice.value = it.message ?: "导入失败" }
        }
    }

    fun selectWorkflow(id: String) {
        viewModelScope.launch {
            repository.select(id).onFailure { _notice.value = it.message ?: "无法打开工作流" }
        }
    }

    fun deleteWorkflow(id: String) {
        viewModelScope.launch {
            repository.delete(id).onFailure { _notice.value = it.message ?: "删除失败" }
        }
    }

    fun renameWorkflow(id: String, name: String) {
        viewModelScope.launch {
            repository.rename(id, name)
                .onSuccess { _notice.value = "已重命名" }
                .onFailure { _notice.value = it.message ?: "重命名失败" }
        }
    }

    fun duplicateWorkflow(id: String) {
        viewModelScope.launch {
            repository.duplicate(id)
                .onSuccess { _notice.value = "已创建副本" }
                .onFailure { _notice.value = it.message ?: "复制失败" }
        }
    }

    fun restoreBuiltin(id: String) {
        viewModelScope.launch {
            repository.restoreBuiltin(id)
                .onSuccess { _notice.value = "已恢复内置模板" }
                .onFailure { _notice.value = it.message ?: "恢复失败" }
        }
    }

    fun exportWorkflow(id: String) {
        viewModelScope.launch {
            repository.exportWorkflow(id)
                .onSuccess { json -> shareWorkflowJson(id, json) }
                .onFailure { _notice.value = it.message ?: "导出失败" }
        }
    }

    private fun shareWorkflowJson(id: String, json: String) {
        runCatching {
            val context = graph.appContext()
            val dir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
            val name = repository.workflows.value.firstOrNull { it.id == id }?.name ?: "workflow"
            val file = java.io.File(dir, "${name.replace(Regex("[\\\\/:*?\"<>|]"), "_")}.json")
            file.writeText(json)
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                android.content.Intent.createChooser(intent, "导出工作流")
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure {
            _notice.value = it.message ?: "导出失败"
        }
    }

    fun updateEditor(state: ComfyEditorState) {
        _editor.value = state
    }

    fun setImage(nodeId: String, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val context = graph.appContext()
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("无法读取图片")
                require(bytes.size <= 25 * 1024 * 1024) { "图片不能超过 25MB" }
                val mime = context.contentResolver.getType(uri) ?: "image/png"
                ComfyImageSource(bytes, mime, uri.lastPathSegment ?: "reference.png")
            }.onSuccess { source ->
                updateEditor(_editor.value.copy(images = _editor.value.images + (nodeId to source)))
            }.onFailure { _notice.value = it.message ?: "读取图片失败" }
        }
    }

    fun clearImage(nodeId: String) {
        updateEditor(_editor.value.copy(images = _editor.value.images - nodeId))
    }

    fun submit() {
        val workflow = repository.selected.value ?: run {
            _notice.value = "请先选择工作流"
            return
        }
        val state = _editor.value
        viewModelScope.launch {
            repository.submit(
                workflow,
                WorkflowDraft(
                    prompt = state.prompt.takeIf { it.isNotBlank() },
                    negative = state.negative.takeIf { it.isNotBlank() },
                    images = emptyMap(),
                    imageSources = state.images,
                    width = state.width,
                    height = state.height,
                    batch = state.batch,
                    seed = state.seed,
                    steps = state.steps,
                    cfg = state.cfg,
                    sampler = state.sampler,
                    scheduler = state.scheduler,
                    models = state.models,
                    loras = state.loras,
                    extra = state.extra,
                ),
            ).onSuccess { _notice.value = "已提交任务" }
                .onFailure { _notice.value = it.message ?: "提交失败" }
        }
    }

    fun cancel(jobId: String) {
        viewModelScope.launch {
            repository.cancelJob(jobId).onFailure { _notice.value = it.message ?: "取消失败" }
        }
    }

    fun pauseQueue() {
        repository.pauseQueue()
    }

    fun resumeQueue() {
        repository.resumeQueue()
    }

    fun clearServerQueue() {
        viewModelScope.launch {
            repository.clearServerQueue()
                .onSuccess { _notice.value = "已清空 ComfyUI 服务器队列" }
                .onFailure { _notice.value = it.message ?: "清空队列失败" }
        }
    }

    fun addPrompt(text: String) {
        val entry = promptStore.add(text)
        if (entry != null) _prompts.value = promptStore.list()
    }

    fun deletePrompt(id: String) {
        promptStore.delete(id)
        _prompts.value = promptStore.list()
    }

    fun usePrompt(entry: PromptEntry) {
        updateEditor(_editor.value.copy(prompt = entry.text))
    }

    fun clearNotice() {
        _notice.value = null
    }

    private fun resetEditor(workflow: ComfyWorkflow?) {
        if (workflow == null) {
            _editor.value = ComfyEditorState()
            return
        }
        val definition = workflow.definition
        _editor.value = ComfyEditorState(
            workflowId = workflow.id,
            prompt = definition.positive?.currentValue?.primitiveText().orEmpty(),
            negative = definition.negative?.currentValue?.primitiveText().orEmpty(),
            width = definition.size?.width?.currentValue?.primitiveInt(),
            height = definition.size?.height?.currentValue?.primitiveInt(),
            batch = definition.batch?.currentValue?.primitiveInt(),
            seed = definition.seed?.currentValue?.primitiveLong(),
            steps = definition.steps?.currentValue?.primitiveInt(),
            cfg = definition.cfg?.currentValue?.primitiveDouble(),
            sampler = definition.sampler?.currentValue?.primitiveText(),
            scheduler = definition.scheduler?.currentValue?.primitiveText(),
            models = definition.models.associate { it.key to it.currentValue.primitiveText() },
            loras = definition.loras.associate { lora ->
                lora.nodeId to LoraSetting(
                    enabled = true,
                    strength = lora.strengthModel?.currentValue?.primitiveDouble(),
                )
            },
        )
    }

    private fun loadOptions(workflow: ComfyWorkflow?) {
        if (workflow == null || connection.value == null) {
            _options.value = ComfyOptionState()
            return
        }
        viewModelScope.launch {
            _options.value = _options.value.copy(loading = true)
            val definition = workflow.definition
            val loaded = LinkedHashMap<String, List<String>>()
            for (model in definition.models) {
                loaded[model.key] = repository.objectInfoOptions(model.classType, model.inputName)
            }
            definition.sampler?.let {
                loaded[it.key] = repository.objectInfoOptions(it.classType, it.inputName)
            }
            definition.scheduler?.let {
                loaded[it.key] = repository.objectInfoOptions(it.classType, it.inputName)
            }
            for (lora in definition.loras) {
                loaded["${lora.nodeId}/${lora.inputName}"] =
                    repository.objectInfoOptions(lora.classType, lora.inputName)
            }
            for (field in definition.generic) {
                if (field.kind == FieldKind.COMBO) {
                    loaded[field.key] = repository.objectInfoOptions(field.classType, field.inputName)
                }
            }
            _options.value = ComfyOptionState(options = loaded, loading = false)
        }
    }

    private fun kotlinx.serialization.json.JsonElement.primitiveText(): String =
        (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.contentOrNull.orEmpty()

    private fun kotlinx.serialization.json.JsonElement.primitiveInt(): Int? =
        primitiveText().toIntOrNull() ?: (this as? JsonPrimitive)?.intOrNull

    private fun kotlinx.serialization.json.JsonElement.primitiveLong(): Long? =
        primitiveText().toLongOrNull() ?: (this as? JsonPrimitive)?.contentOrNull?.toLongOrNull()

    private fun kotlinx.serialization.json.JsonElement.primitiveDouble(): Double? =
        primitiveText().toDoubleOrNull() ?: (this as? JsonPrimitive)?.doubleOrNull
}
