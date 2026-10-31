package com.aico.mobile.ui.comfy

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.aico.mobile.AppGraph
import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.api.RunEventParser
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.api.isRetryableRequestFailure
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.MediaRef
import com.aico.mobile.data.dto.RunRequest
import com.aico.mobile.data.dto.WorkflowInfo
import com.aico.mobile.data.dto.attachments
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.components.LoadingOverlay
import com.aico.mobile.ui.components.StatusPill
import com.aico.mobile.ui.theme.AicoBlack
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.util.AspectRatios
import com.aico.mobile.util.ErrorMessages
import com.aico.mobile.util.MegapixelOptions
import com.aico.mobile.util.PollBackoff
import com.aico.mobile.util.computeSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface RunUiState {
    data object Editing : RunUiState
    data object Submitting : RunUiState
    data class Running(
        val runId: String,
        val stage: String,
        val queue: Int? = null,
        val elapsedMs: Long = 0,
    ) : RunUiState
    data class Done(val attachments: List<Attachment>) : RunUiState
    data class Failed(val message: String) : RunUiState
}

@Composable
fun RunScreen(graph: AppGraph, onBack: () -> Unit) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val workflowState by graph.selectedWorkflow.collectAsStateWithLifecycle()
    val workflow = workflowState ?: return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var prompt by rememberSaveable { mutableStateOf("") }
    var negative by rememberSaveable { mutableStateOf("") }
    var ratioLabel by rememberSaveable {
        mutableStateOf(workflow.resolution?.currentRatio ?: "1:1")
    }
    var megapixels by rememberSaveable {
        mutableStateOf(workflow.resolution?.currentMegapixels ?: 1.0)
    }
    val media = remember { mutableStateMapOf<String, Attachment>() }
    var conversationId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSlot by remember { mutableStateOf<String?>(null) }
    var uploadingSlot by remember { mutableStateOf<String?>(null) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    var ui by remember { mutableStateOf<RunUiState>(RunUiState.Editing) }
    var error by remember { mutableStateOf<String?>(null) }
    var artifacts by remember { mutableStateOf<List<Attachment>>(emptyList()) }
    var viewing by remember { mutableStateOf<Pair<List<Attachment>, Int>?>(null) }
    var tick by remember { mutableIntStateOf(0) }

    suspend fun ensureConversation(): String {
        conversationId?.let { return it }
        val created = session.client.createConversation()
        conversationId = created.id
        return created.id
    }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val slot = pendingSlot
        pendingSlot = null
        if (uri == null || slot == null) return@rememberLauncherForActivityResult
        scope.launch {
            uploadingSlot = slot
            uploadProgress = 0f
            try {
                val (bytes, mime, name) = withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val mime = resolver.getType(uri) ?: "image/jpeg"
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                        ?: "image"
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("无法读取图片")
                    Triple(bytes, mime, name)
                }
                require(bytes.size <= 20 * 1024 * 1024) { "图片不能超过 20MB" }
                require(mime.startsWith("image/")) { "请选择图片" }
                val conversation = ensureConversation()
                val uploaded = session.client.uploadImage(
                    conversationId = conversation,
                    bytes = bytes,
                    mime = mime,
                    name = name,
                ) { sent, total ->
                    uploadProgress = if (total > 0) sent.toFloat() / total else 0f
                }
                media[slot] = uploaded
            } catch (exception: Exception) {
                error = ErrorMessages.messageFor(exception)
            } finally {
                uploadingSlot = null
                uploadProgress = 0f
            }
        }
    }

    fun submit() {
        val problem = validateRun(workflow, media)
        if (problem != null) {
            error = problem
            return
        }
        scope.launch {
            ui = RunUiState.Submitting
            artifacts = emptyList()
            try {
                val conversation = ensureConversation()
                val refs = workflow.mediaTargets.mapNotNull { target ->
                    media[target.nodeId]?.let { MediaRef(attachmentId = it.id, slot = target.nodeId) }
                }
                val ratio = AspectRatios.firstOrNull { it.label == ratioLabel } ?: AspectRatios.first()
                val request = RunRequest(
                    conversationId = conversation,
                    filename = workflow.filename,
                    prompt = prompt.trim(),
                    negativePrompt = negative.trim().ifEmpty { null },
                    aspectRatio = if (workflow.supportsResolution) ratio.label else null,
                    megapixels = if (workflow.supportsResolution) megapixels else null,
                    attachmentIds = refs.mapNotNull { it.attachmentId },
                    media = refs,
                )
                val response = session.client.run(request)
                graph.markOnline()
                ui = RunUiState.Running(response.runId, "已提交")
                tick = 0
            } catch (exception: UnauthorizedException) {
                graph.markExpired()
                ui = RunUiState.Failed(ErrorMessages.EXPIRED)
            } catch (exception: Exception) {
                ui = RunUiState.Failed(ErrorMessages.messageFor(exception))
            }
        }
    }

    LaunchedEffect(ui is RunUiState.Running) {
        while (ui is RunUiState.Running) {
            delay(1000)
            tick += 1
        }
    }

    LaunchedEffect(lifecycleOwner, (ui as? RunUiState.Running)?.runId) {
        val runId = (ui as? RunUiState.Running)?.runId ?: return@LaunchedEffect
        var since = 0
        var failures = 0
        var initial = true
        var lastFailure: Exception? = null
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                if (!initial) {
                    val wait = if (failures == 0) 1200L else PollBackoff.delayMs(failures)
                    delay(wait)
                    if (PollBackoff.exhausted(failures)) {
                        val message = lastFailure?.let { ErrorMessages.messageFor(it) }
                            ?: ErrorMessages.GENERIC
                        graph.markOffline(message)
                        ui = RunUiState.Failed(message)
                        break
                    }
                }
                initial = false
                val response = try {
                    session.client.events(runId, since)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (exception: UnauthorizedException) {
                    graph.markExpired()
                    ui = RunUiState.Failed(ErrorMessages.EXPIRED)
                    break
                } catch (exception: ApiException) {
                    // The desktop answered, so the link itself is up.
                    graph.markOnline()
                    if (exception.status in 400..499) {
                        ui = RunUiState.Failed(ErrorMessages.messageFor(exception))
                        break
                    }
                    failures += 1
                    lastFailure = exception
                    continue
                } catch (exception: Exception) {
                    if (!isRetryableRequestFailure(exception)) {
                        ui = RunUiState.Failed(ErrorMessages.messageFor(exception))
                        break
                    }
                    // Transport failure: retry only within the shared budget.
                    failures += 1
                    lastFailure = exception
                    continue
                }
                failures = 0
                graph.markOnline()
                since = response.next
                for (raw in response.events) {
                    val event = runCatching { RunEventParser.parse(raw) }.getOrNull()
                        ?: continue
                    when (event) {
                        is RunEvent.Status -> {
                            val running = ui as? RunUiState.Running
                            if (running != null) ui = running.copy(stage = event.message)
                        }
                        is RunEvent.Generation -> {
                            val running = ui as? RunUiState.Running
                            if (running != null) {
                                val stage = when (event.phase) {
                                    "queued" -> "排队中"
                                    "running" -> "生成中"
                                    "done" -> "收尾"
                                    else -> event.phase
                                }
                                ui = running.copy(
                                    stage = stage,
                                    queue = event.queuePosition,
                                    elapsedMs = event.elapsedMs ?: running.elapsedMs,
                                )
                            }
                        }
                        is RunEvent.Artifact -> {
                            artifacts = (artifacts + event.attachments).distinctBy { it.id }
                        }
                        is RunEvent.Done -> {
                            val list = event.assistant.attachments().ifEmpty { artifacts }
                            ui = RunUiState.Done(list)
                            artifacts = list
                        }
                        is RunEvent.Error -> ui = RunUiState.Failed(event.message.ifBlank { "运行失败" })
                        is RunEvent.Cancelled -> ui = RunUiState.Failed("已取消")
                        else -> Unit
                    }
                }
                if (response.finished) break
            }
        }
    }

    val running = ui as? RunUiState.Running
    val locked = ui is RunUiState.Submitting || running != null || uploadingSlot != null

    Column(
        Modifier
            .fillMaxSize()
            .background(AicoBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = !locked) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = AicoText)
            }
            Column(Modifier.weight(1f)) {
                Text(workflow.name, color = AicoText, style = MaterialTheme.typography.titleMedium)
                Text(workflow.folder, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
            }
        }

        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (workflow.promptMode == "structured") {
                Text("此工作流使用结构化提示词，运行时沿用保存的提示词。", color = AicoWarning)
            } else if (workflow.promptMode == "simple") {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it.take(6000) },
                    label = { Text("提示词") },
                    placeholder = { Text("描述画面；留空则沿用工作流默认值") },
                    minLines = 3,
                    enabled = !locked,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (workflow.hasNegative) {
                    OutlinedTextField(
                        value = negative,
                        onValueChange = { negative = it.take(2000) },
                        label = { Text("负面提示词") },
                        minLines = 2,
                        enabled = !locked,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (workflow.mediaTargets.isNotEmpty()) {
                Text("参考素材", color = AicoText, style = MaterialTheme.typography.titleSmall)
                workflow.mediaTargets.forEach { target ->
                    val current = media[target.nodeId]
                    val isVideo = target.kind != "image"
                    Row(
                        Modifier.fillMaxWidth()
                            .background(AicoCard, RoundedCornerShape(16.dp))
                            .clickable(enabled = !locked && !isVideo) {
                                pendingSlot = target.nodeId
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(56.dp).background(AicoCard, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (current != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(session.client.attachmentUrl(current.id))
                                        .httpHeaders(
                                            NetworkHeaders.Builder()
                                                .add("Authorization", "Bearer ${session.client.session}")
                                                .build()
                                        )
                                        .build(),
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                )
                            } else {
                                Text(if (isVideo) "视频" else "图片", color = AicoMuted)
                            }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(target.title.ifBlank { target.label }, color = AicoText)
                            Text(
                                if (isVideo) "视频素材请在桌面端运行" else if (current == null) "点击选择图片" else current.name,
                                color = if (isVideo) AicoDanger else AicoMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (uploadingSlot == target.nodeId) {
                                LinearProgressIndicator(
                                    progress = { uploadProgress },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                )
                            }
                        }
                        if (current != null && !locked) {
                            TextButton(onClick = { media.remove(target.nodeId) }) { Text("移除") }
                        }
                    }
                }
            }

            if (workflow.supportsResolution) {
                Text("输出尺寸", color = AicoText, style = MaterialTheme.typography.titleSmall)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AspectRatios.forEach { ratio ->
                        FilterChip(
                            selected = ratio.label == ratioLabel,
                            onClick = { ratioLabel = ratio.label },
                            enabled = !locked,
                            label = { Text(ratio.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MegapixelOptions.forEach { option ->
                        FilterChip(
                            selected = option == megapixels,
                            onClick = { megapixels = option },
                            enabled = !locked,
                            label = { Text("${option}MP") },
                        )
                    }
                }
                val ratio = AspectRatios.firstOrNull { it.label == ratioLabel } ?: AspectRatios.first()
                val (width, height) = computeSize(
                    ratio,
                    megapixels,
                    workflow.resolution?.multiple ?: 64,
                )
                Text("$width × $height", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
            }

            if (ui is RunUiState.Editing || ui is RunUiState.Failed) {
                Button(
                    onClick = { submit() },
                    enabled = !locked,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("运行工作流") }
            }

            when (val current = ui) {
                RunUiState.Submitting -> Row(
                    Modifier.fillMaxWidth().background(AicoCard, RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("正在提交…", color = AicoText, modifier = Modifier.padding(start = 12.dp))
                }
                is RunUiState.Running -> Column(
                    Modifier.fillMaxWidth().background(AicoCard, RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("运行中", AicoSuccess)
                        Text(current.stage, color = AicoText, modifier = Modifier.padding(start = 10.dp))
                    }
                    if (current.queue != null) {
                        Text("排队位次：${current.queue}", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                    }
                    val elapsed = if (current.elapsedMs > 0) current.elapsedMs else tick * 1000L
                    Text("已用时 ${elapsed / 1000} 秒", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                runCatching { session.client.cancel(current.runId) }
                            }
                        }
                    ) { Text("取消") }
                }
                is RunUiState.Done -> Column(
                    Modifier.fillMaxWidth().background(AicoCard, RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill("完成", AicoSuccess)
                        Text("${current.attachments.size} 个结果", color = AicoText, modifier = Modifier.padding(start = 10.dp))
                    }
                    if (current.attachments.isEmpty()) {
                        Text("结果已写入 Aico 会话，请在对话中查看。", color = AicoMuted)
                    } else {
                        current.attachments.chunked(2).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { item ->
                                    val index = current.attachments.indexOf(item)
                                    Box(
                                        Modifier.weight(1f).height(150.dp)
                                            .background(AicoCard, RoundedCornerShape(12.dp))
                                            .clickable {
                                                viewing = current.attachments to index
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (item.kind == "video") {
                                            Text("视频", color = AicoMuted)
                                        } else {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(session.client.attachmentUrl(item.id))
                                                    .httpHeaders(
                                                        NetworkHeaders.Builder()
                                                            .add("Authorization", "Bearer ${session.client.session}")
                                                            .build()
                                                    )
                                                    .build(),
                                                contentDescription = item.name,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Box(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                ui = RunUiState.Editing
                                artifacts = emptyList()
                            }
                        ) { Text("再次运行") }
                        if (current.attachments.isNotEmpty()) {
                            OutlinedButton(onClick = { viewing = current.attachments to 0 }) {
                                Text("查看结果")
                            }
                        }
                    }
                }
                is RunUiState.Failed -> Column(
                    Modifier.fillMaxWidth().background(AicoCard, RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill("失败", AicoDanger)
                    Text(current.message, color = AicoMuted)
                    Button(onClick = { ui = RunUiState.Editing }) { Text("返回编辑") }
                }
                RunUiState.Editing -> Unit
            }

            if (artifacts.isNotEmpty() && ui is RunUiState.Running) {
                Text("生成中的结果", color = AicoText, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    artifacts.filter { it.kind == "image" }.take(4).forEach { item ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(session.client.attachmentUrl(item.id))
                                .httpHeaders(
                                    NetworkHeaders.Builder()
                                        .add("Authorization", "Bearer ${session.client.session}")
                                        .build()
                                )
                                .build(),
                            contentDescription = item.name,
                            modifier = Modifier.size(72.dp),
                        )
                    }
                }
            }
            Box(Modifier.height(24.dp))
        }
    }

    if (ui is RunUiState.Submitting) LoadingOverlay("正在提交…")
    error?.let {
        AicoGlassDialog(
            onDismissRequest = { error = null },
            title = { Text("无法运行", color = AicoText) },
            text = { Text(it, color = AicoMuted) },
            confirmButton = { TextButton(onClick = { error = null }) { Text("知道了") } },
        )
    }
    viewing?.let { (list, index) ->
        ResultViewer(
            attachments = list,
            startIndex = index,
            client = session.client,
            onDismiss = { viewing = null },
        )
    }
}
