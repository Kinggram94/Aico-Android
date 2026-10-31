package com.aico.mobile.ui.comfyui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyDraftMemory
import com.aico.mobile.data.comfyui.ComfyDraftValues
import com.aico.mobile.data.comfyui.ComfyImageSource
import com.aico.mobile.data.comfyui.ComfyJob
import com.aico.mobile.data.comfyui.ComfyProgress
import com.aico.mobile.data.comfyui.ComfyReferenceHandoff
import com.aico.mobile.data.comfyui.ComfyResult
import com.aico.mobile.data.comfyui.ComfyWorkflow
import com.aico.mobile.data.comfyui.FieldKind
import com.aico.mobile.data.comfyui.FieldRef
import com.aico.mobile.data.comfyui.WorkflowDefinition
import com.aico.mobile.data.comfyui.WorkflowDraft
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoPhotoPickerSheet
import com.aico.mobile.ui.components.AicoGlassBackground
import com.aico.mobile.ui.components.AicoCenterDialog
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.components.PressableBox
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.components.glassSheet
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoContentCard
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassHairline
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoGridGap
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnAccent
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoRadiusImage
import com.aico.mobile.ui.theme.AicoScrim
import com.aico.mobile.ui.theme.AicoShapePill
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import kotlin.random.Random

private data class PickedImage(
    val uri: Uri?,
    val bytes: ByteArray,
    val mime: String,
    val name: String,
)

private data class LoraUiState(
    val enabled: Boolean = true,
    val name: String = "",
    val strength: String = "",
    val clipStrength: String = "",
)

private fun loraDraftValues(
    definition: WorkflowDefinition,
    states: Map<String, LoraUiState>,
): Map<String, com.aico.mobile.data.comfyui.LoraSetting> =
    definition.loras.mapNotNull { lora ->
        val state = states[lora.nodeId] ?: return@mapNotNull null
        val name = state.name.trim().takeIf {
            it.isNotBlank() && it != lora.currentValue.fieldText()
        }
        val strength = state.strength.trim().toDoubleOrNull()
        val clip = state.clipStrength.trim().toDoubleOrNull()
        if (!state.enabled || name != null || strength != null || clip != null) {
            lora.nodeId to com.aico.mobile.data.comfyui.LoraSetting(
                enabled = state.enabled,
                strength = strength,
                clipStrength = clip,
                name = name,
            )
        } else {
            null
        }
    }.toMap()

@Composable
fun ComfyGenerateScreen(
    graph: AppGraph,
    backdrop: com.kyant.backdrop.Backdrop,
    onOpenLibrary: () -> Unit,
) {
    val workflow by graph.comfy.selected.collectAsStateWithLifecycle()
    val activeJob by graph.comfy.activeJob.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var importError by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            try {
                val file = readPickedFile(context, uri)
                graph.comfy.importWorkflow(file.bytes, file.name).fold(
                    onSuccess = { imported ->
                        Toast.makeText(context, "已导入并选中「${imported.name}」", Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { importError = workflowImportError(it.message) },
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                importError = workflowImportError(error.message)
            } finally {
                importing = false
            }
        }
    }

    if (workflow == null) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = comfyTopInset(), bottom = ComfyBottomSpace),
            contentAlignment = Alignment.Center,
        ) {
            ComfyEmptyState(
                icon = Icons.Outlined.AutoAwesome,
                title = "先选一个工作流",
                message = "导入 ComfyUI 导出的 API 格式工作流，填写提示词后就能直接生成。",
                primaryLabel = if (importing) "导入中…" else "导入 API 工作流",
                onPrimary = {
                    if (!importing) {
                        importer.launch(
                            arrayOf(
                                "application/json",
                                "text/json",
                                "text/plain",
                                "application/octet-stream",
                            ),
                        )
                    }
                },
                secondaryLabel = "去工作流库",
                onSecondary = onOpenLibrary,
            )
        }
    } else {
        GenerateForm(
            graph = graph,
            backdrop = backdrop,
            workflow = workflow!!,
            activeJob = activeJob?.takeIf {
                it.workflowId == workflow!!.id || it.status.isActive
            },
            onOpenLibrary = onOpenLibrary,
        )
    }

    importError?.let { message ->
        AicoGlassDialog(
            onDismissRequest = { importError = null },
            title = { Text("导入失败", color = AicoText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(message, color = AicoDanger)
                    Text(
                        "提示：在 ComfyUI 菜单中选择「导出（API）」，普通的界面格式 JSON 不能直接运行。",
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { importError = null }) { Text("知道了") }
            },
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GenerateForm(
    graph: AppGraph,
    backdrop: com.kyant.backdrop.Backdrop,
    workflow: ComfyWorkflow,
    activeJob: ComfyJob?,
    onOpenLibrary: () -> Unit,
) {
    val definition = workflow.definition
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val progress by graph.comfy.progress.collectAsStateWithLifecycle()
    val gallery by graph.comfy.gallery.collectAsStateWithLifecycle()
    val rememberedDraft = remember(workflow.id) { ComfyDraftMemory.get(workflow.id) }
    val previewJob = activeJob?.takeIf { it.results.isNotEmpty() }
        ?: gallery.firstOrNull { it.workflowId == workflow.id && it.results.isNotEmpty() }
    val previewResults = previewJob?.results.orEmpty()

    var prompt by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.prompt ?: definition.positive?.currentValue?.fieldText().orEmpty())
    }
    var promptSheetOpen by rememberSaveable(workflow.id) { mutableStateOf(false) }
    var negative by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.negative ?: definition.negative?.currentValue?.fieldText().orEmpty())
    }
    var width by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.width ?: definition.size?.width?.currentValue?.fieldText().orEmpty())
    }
    var height by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.height ?: definition.size?.height?.currentValue?.fieldText().orEmpty())
    }
    var batch by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.batch ?: definition.batch?.currentValue?.fieldText().orEmpty())
    }
    var seed by rememberSaveable(workflow.id) {
        mutableStateOf(rememberedDraft?.seed ?: definition.seed?.currentValue?.fieldText().orEmpty())
    }
    var seedLocked by rememberSaveable(workflow.id) { mutableStateOf(true) }
    var promptsExpanded by rememberSaveable(workflow.id) {
        mutableStateOf(definition.extraPrompts.isNotEmpty())
    }
    var settingsExpanded by rememberSaveable(workflow.id) { mutableStateOf(false) }
    var promptFocused by remember { mutableStateOf(false) }
    val imeVisible = WindowInsets.isImeVisible
    var customSize by rememberSaveable(workflow.id) { mutableStateOf(rememberedDraft?.customSize == true) }
    val loraState = remember(workflow.id) {
        mutableStateMapOf<String, LoraUiState>().apply {
            definition.loras.forEach { lora ->
                val saved = rememberedDraft?.loras?.get(lora.nodeId)
                put(
                    lora.nodeId,
                    LoraUiState(
                        enabled = saved?.enabled ?: true,
                        name = saved?.name ?: lora.currentValue.fieldText(),
                        strength = saved?.strength?.toString()
                            ?: lora.strengthModel?.currentValue?.fieldText().orEmpty(),
                        clipStrength = saved?.clipStrength?.toString()
                            ?: lora.strengthClip?.currentValue?.fieldText().orEmpty(),
                    ),
                )
            }
        }
    }
    val loraOptions = remember(workflow.id) {
        mutableStateMapOf<String, List<String>>()
    }
    LaunchedEffect(workflow.id) {
        definition.loras.forEach { lora ->
            if (loraOptions[lora.nodeId] == null) {
                loraOptions[lora.nodeId] =
                    graph.comfy.objectInfoOptions(lora.classType, lora.inputName)
            }
        }
    }
    val extraPromptValues = remember(workflow.id) {
        mutableStateMapOf<String, String>().apply {
            definition.extraPrompts.forEach { field ->
                put(
                    field.key,
                    rememberedDraft?.extraPrompts?.get(field.key)
                        ?: field.currentValue.fieldText(),
                )
            }
        }
    }
    val extraPromptDraft = extraPromptValues.toMap()
    val loraDraft = loraDraftValues(definition, loraState)
    LaunchedEffect(
        prompt,
        negative,
        width,
        height,
        batch,
        seed,
        customSize,
        extraPromptDraft,
        loraDraft,
    ) {
        ComfyDraftMemory.put(
            workflow.id,
            ComfyDraftValues(
                prompt = prompt,
                negative = negative,
                width = width,
                height = height,
                batch = batch,
                seed = seed,
                customSize = customSize,
                extraPrompts = extraPromptDraft,
                loras = loraDraft,
            ),
        )
    }
    var submitting by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingSlot by remember { mutableStateOf<String?>(null) }
    var showPhotoPicker by remember { mutableStateOf(false) }
    var readingSlot by remember { mutableStateOf<String?>(null) }
    var readingReference by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Pair<List<ComfyResult>, Int>?>(null) }

    val picked = remember(workflow.id) { mutableStateMapOf<String, PickedImage>() }
    val extras = remember(workflow.id) {
        mutableStateMapOf<String, String>().apply {
            definition.generic.forEach { put(it.key, it.currentValue.fieldText()) }
        }
    }
    // Gallery handoff: assign a downloaded result to the first free image slot.
    val pendingReference by ComfyReferenceHandoff.pending.collectAsStateWithLifecycle()
    LaunchedEffect(workflow.id, pendingReference) {
        if (pendingReference == null) return@LaunchedEffect
        val source = ComfyReferenceHandoff.consume() ?: return@LaunchedEffect
        if (definition.images.isEmpty()) {
            Toast.makeText(context, "当前工作流没有参考图槽位", Toast.LENGTH_SHORT).show()
            return@LaunchedEffect
        }
        val slot = definition.images.firstOrNull { picked[it.nodeId] == null }
            ?: definition.images.first()
        picked[slot.nodeId] = PickedImage(
            uri = null,
            bytes = source.bytes,
            mime = source.mime,
            name = source.name,
        )
        Toast.makeText(context, "已放入参考图「${slot.label}」", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(activeJob?.id) {
        if (activeJob != null) scroll.animateScrollTo(0)
    }

    fun pickImage(slot: String) {
        if (readingSlot != null) return
        pendingSlot = slot
        showPhotoPicker = true
    }

    fun consumePickedImages(uris: List<Uri>) {
        val slot = pendingSlot
        pendingSlot = null
        val uri = uris.firstOrNull()
        if (uri == null || slot == null) return
        scope.launch {
            readingSlot = slot
            try {
                val file = readPickedFile(context, uri)
                require(file.mime.startsWith("image/")) { "请选择图片文件" }
                require(file.bytes.size <= 20 * 1024 * 1024) { "图片不能超过 20MB" }
                picked[slot] = PickedImage(uri, file.bytes, file.mime, file.name)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                error = exception.comfyMessage("读取图片失败")
            } finally {
                readingSlot = null
            }
        }
    }

    fun useResultAsReference(result: ComfyResult) {
        if (result.localPath.isBlank() || readingSlot != null || readingReference) return
        if (definition.images.isEmpty()) {
            Toast.makeText(context, "当前工作流没有参考图槽位", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            readingReference = true
            try {
                val bytes = withContext(Dispatchers.IO) { File(result.localPath).readBytes() }
                val slot = definition.images.firstOrNull { picked[it.nodeId] == null }
                    ?: definition.images.first()
                picked[slot.nodeId] = PickedImage(
                    uri = null,
                    bytes = bytes,
                    mime = result.mime.takeIf { it.startsWith("image/") } ?: "image/png",
                    name = result.filename,
                )
                viewer = null
                Toast.makeText(context, "已放入参考图「${slot.label}」", Toast.LENGTH_SHORT).show()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                error = exception.comfyMessage("读取图片失败")
            } finally {
                readingReference = false
            }
        }
    }

    fun requiredInt(text: String, label: String): Int =
        text.trim().toIntOrNull() ?: throw IllegalArgumentException("「$label」需要填写整数")

    fun requiredLong(text: String, label: String): Long =
        text.trim().toLongOrNull() ?: throw IllegalArgumentException("「$label」需要填写整数")

    fun requiredDouble(text: String, label: String): Double =
        text.trim().toDoubleOrNull() ?: throw IllegalArgumentException("「$label」需要填写数字")

    fun extraEdits(): Map<String, JsonElement> {
        val edits = LinkedHashMap<String, JsonElement>()
        for (field in definition.generic) {
            val text = extras[field.key] ?: continue
            if (text == field.currentValue.fieldText()) continue
            edits[field.key] = when (field.kind) {
                FieldKind.INT -> JsonPrimitive(requiredLong(text, field.label))
                FieldKind.FLOAT -> JsonPrimitive(requiredDouble(text, field.label))
                FieldKind.BOOLEAN -> {
                    val normalized = text.trim().lowercase()
                    JsonPrimitive(
                        when (normalized) {
                            "true", "1", "是" -> true
                            "false", "0", "否" -> false
                            else -> throw IllegalArgumentException("「${field.label}」需要填写 true 或 false")
                        },
                    )
                }
                FieldKind.TEXT, FieldKind.COMBO -> JsonPrimitive(text)
            }
        }
        for (field in definition.extraPrompts) {
            val text = extraPromptValues[field.key] ?: continue
            if (text == field.currentValue.fieldText()) continue
            edits[field.key] = JsonPrimitive(text)
        }
        return edits
    }

    fun submit() {
        if (submitting || activeJob?.status?.isActive == true) return
        val loras = definition.loras.mapNotNull { lora ->
            val state = loraState[lora.nodeId] ?: return@mapNotNull null
            fun weight(text: String, label: String): Double? {
                if (text.isBlank()) return null
                return text.trim().toDoubleOrNull()
                    ?: throw IllegalArgumentException("「$label」需要填写数字")
            }
            val strength = weight(state.strength, "${lora.label} 模型权重")
            val clip = weight(state.clipStrength, "${lora.label} CLIP 权重")
            val name = state.name.trim().takeIf {
                it.isNotBlank() && it != lora.currentValue.fieldText()
            }
            if (!state.enabled || name != null || strength != null || clip != null) {
                lora.nodeId to com.aico.mobile.data.comfyui.LoraSetting(
                    enabled = state.enabled,
                    strength = strength,
                    clipStrength = clip,
                    name = name,
                )
            } else {
                null
            }
        }.toMap()
        val draft = try {
            WorkflowDraft(
                prompt = definition.positive?.let { prompt },
                negative = definition.negative?.let { negative },
                imageSources = picked.mapValues { (_, image) ->
                    ComfyImageSource(image.bytes, image.mime, image.name)
                },
                width = definition.size?.width?.let { requiredInt(width, "宽度") },
                height = definition.size?.height?.let { requiredInt(height, "高度") },
                batch = definition.batch?.let { requiredInt(batch, "批次") },
                seed = definition.seed?.let { requiredLong(seed, "随机种子") },
                loras = loras,
                extra = extraEdits(),
            )
        } catch (exception: Exception) {
            error = exception.message ?: "参数不正确"
            return
        }
        scope.launch {
            submitting = true
            graph.comfy.submit(workflow, draft).onFailure { failure ->
                error = failure.comfyMessage("提交失败")
            }
            submitting = false
        }
    }

    fun cancelActive() {
        val job = activeJob ?: return
        if (cancelling || !job.status.isActive) return
        scope.launch {
            cancelling = true
            graph.comfy.cancel().onFailure { failure ->
                error = failure.comfyMessage("取消失败")
            }
            cancelling = false
        }
    }

    // The prompt-library button samples this layer instead of the shell's: glass
    // drawn inside the layer it captures recursed in libhwui and crashed.
    val formGlassBackdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize().imePadding()) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(formGlassBackdrop)
                .background(AicoBackground),
        )
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = ComfyContentPadding)
                .padding(top = comfyTopInset(), bottom = ComfyBottomSpace + 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GenerationPreview(
                workflowName = workflow.name,
                job = activeJob,
                result = previewResults.firstOrNull(),
                results = previewResults,
                progress = progress,
                submitting = submitting,
                cancelling = cancelling,
                onOpen = { results, index -> viewer = results to index },
                onCancel = { cancelActive() },
                onStart = { submit() },
                onSwitchWorkflow = onOpenLibrary,
                showStart = !(promptFocused && imeVisible),
            )
            val promptInputCount =
                (if (definition.positive != null) 1 else 0) +
                    definition.extraPrompts.size +
                    (if (definition.negative != null) 1 else 0)
            if (promptInputCount > 0) {
                ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(enabled = promptInputCount > 1) {
                                promptsExpanded = !promptsExpanded
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "提示词",
                            color = AicoText,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        if (promptInputCount > 1) {
                            Text(
                                if (promptsExpanded) "收起" else "$promptInputCount 个输入",
                                color = AicoMuted,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            Icon(
                                Icons.Outlined.ExpandMore,
                                contentDescription = if (promptsExpanded) "收起提示词" else "展开全部提示词",
                                tint = AicoMuted,
                                modifier = Modifier
                                    .padding(start = 2.dp)
                                    .size(18.dp)
                                    .rotate(if (promptsExpanded) 180f else 0f),
                            )
                        }
                        if (definition.positive != null) {
                            Box(Modifier.padding(start = 8.dp)) {
                                AicoCircleIconButton(
                                    icon = Icons.Outlined.MenuBook,
                                    contentDescription = "提示词库",
                                    onClick = { promptSheetOpen = true },
                                    backdrop = formGlassBackdrop,
                                    underlay = AicoBackground,
                                )
                            }
                        }
                    }
                    if (definition.positive != null) {
                        ComfyPromptField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            placeholder = "描述你想生成的画面",
                            minLines = if (promptsExpanded) 3 else 4,
                            onFocusChanged = { promptFocused = it },
                        )
                    }
                    if (promptsExpanded || definition.positive == null) {
                        definition.extraPrompts.forEach { field ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    field.label,
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                ComfyPromptField(
                                    value = extraPromptValues[field.key]
                                        ?: field.currentValue.fieldText(),
                                    onValueChange = { extraPromptValues[field.key] = it },
                                    minLines = 2,
                                    onFocusChanged = { promptFocused = it },
                                )
                            }
                        }
                        if (definition.negative != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "负向提示词",
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                ComfyPromptField(
                                    value = negative,
                                    onValueChange = { negative = it },
                                    placeholder = "不希望出现的内容（可选）",
                                    minLines = 2,
                                    onFocusChanged = { promptFocused = it },
                                )
                            }
                        }
                    }
                }
            }
            if (definition.images.isNotEmpty()) {
                ImageSlots(
                    slots = definition.images,
                    picked = picked,
                    readingSlot = readingSlot,
                    onPick = { pickImage(it) },
                    onRemove = { nodeId -> picked.remove(nodeId) },
                )
            }
            if (definition.size != null || definition.batch != null ||
                definition.seed != null || definition.loras.isNotEmpty()
            ) {
                QuickParamsRow(
                    sizeLabel = if (definition.size != null) {
                        listOf(width, height)
                            .filter { it.isNotBlank() }
                            .joinToString(" × ")
                            .ifBlank { "尺寸" }
                    } else {
                        null
                    },
                    batchLabel = if (definition.batch != null) {
                        "${batch.ifBlank { "1" }} 张"
                    } else {
                        null
                    },
                    seedLabel = if (definition.seed != null) {
                        if (seedLocked) "种子固定" else "种子随机"
                    } else {
                        null
                    },
                    expanded = settingsExpanded,
                    onClick = { settingsExpanded = !settingsExpanded },
                )
                if (settingsExpanded) {
                    MoreSettingsContent(
                        definition = definition,
                        width = width,
                        height = height,
                        batch = batch,
                        seed = seed,
                        seedLocked = seedLocked,
                        customSize = customSize,
                        loras = definition.loras,
                        loraState = loraState,
                        loraOptions = loraOptions,
                        onWidthChange = { width = it.filter { ch -> ch.isDigit() } },
                        onHeightChange = { height = it.filter { ch -> ch.isDigit() } },
                        onBatchChange = { batch = it },
                        onSeedChange = { seed = it.filter { ch -> ch.isDigit() } },
                        onSeedLockedChange = { seedLocked = it },
                        onCustomSizeChange = { customSize = it },
                        onLoraChange = { nodeId, state -> loraState[nodeId] = state },
                    )
                }
            }
            ComfySpacer(8)
        }
    }

    if (promptSheetOpen && definition.positive != null) {
        ComfyPromptLibraryDialog(
            onDismiss = { promptSheetOpen = false },
            onPick = { text ->
                prompt = text
                promptSheetOpen = false
            },
        )
    }

    error?.let { message ->
        AicoGlassDialog(
            onDismissRequest = { error = null },
            title = { Text("出错了", color = AicoText) },
            text = { Text(message, color = AicoMuted) },
            confirmButton = {
                TextButton(onClick = { error = null }) { Text("知道了") }
            },
        )
    }

    viewer?.let { (results, index) ->
        ComfyResultViewer(
            results = results,
            startIndex = index,
            onDismiss = { viewer = null },
            onUseAsReference = { result -> useResultAsReference(result) },
            onDelete = { result ->
                if (result.localPath.isNotBlank()) {
                    scope.launch {
                        graph.comfy.deleteGalleryItems(setOf(result.localPath))
                            .onSuccess { viewer = null }
                            .onFailure { error = it.comfyMessage("删除图片失败") }
                    }
                }
            },
        )
    }

    if (showPhotoPicker) {
        AicoPhotoPickerSheet(
            remainingSlots = 1,
            onPicked = { uris ->
                consumePickedImages(uris)
                showPhotoPicker = false
            },
            onDismiss = { showPhotoPicker = false },
        )
    }
}

@Composable
private fun ComfyPromptField(
    value: String,
    onValueChange: (String) -> Unit,
    minLines: Int,
    placeholder: String? = null,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = placeholder?.let { { Text(it, color = AicoMuted) } },
        minLines = minLines,
        maxLines = 12,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            focusedContainerColor = AicoContentField,
            unfocusedContainerColor = AicoContentField,
            cursorColor = AicoText,
            focusedTextColor = AicoText,
            unfocusedTextColor = AicoText,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChanged(it.isFocused) },
    )
}

@Composable
private fun GenerationPreview(
    workflowName: String,
    job: ComfyJob?,
    result: ComfyResult?,
    results: List<ComfyResult>,
    progress: ComfyProgress?,
    submitting: Boolean,
    cancelling: Boolean,
    onOpen: (List<ComfyResult>, Int) -> Unit,
    onCancel: () -> Unit,
    onStart: () -> Unit,
    onSwitchWorkflow: () -> Unit,
    showStart: Boolean,
) {
    val shape = RoundedCornerShape(28.dp)
    val running = job?.status?.isActive == true || submitting
    val image = result?.takeIf { it.mime.startsWith("image/") }
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .clip(shape)
            .background(AicoContentCard)
            .clickable(enabled = results.isNotEmpty()) { onOpen(results, 0) },
    ) {
        if (image != null) {
            AsyncImage(
                model = File(image.localPath),
                contentDescription = image.filename,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.6f),
                    ),
                ),
            )
        } else {
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(AicoGlassCardTint)
                        .border(1.dp, AicoContentBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = AicoText,
                        modifier = Modifier.size(25.dp),
                    )
                }
            }
        }

        val statusLabel = when {
            submitting -> "提交中"
            job != null -> job.status.label()
            result != null -> "最近结果"
            else -> null
        }
        if (statusLabel != null) {
            val statusColor = if (job != null) job.status.color() else AicoMuted
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 12.dp, top = 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(6.dp).background(statusColor, CircleShape))
                Text(
                    statusLabel,
                    color = Color.White,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
        }
        if (running && !submitting && !showStart) {
            ComfyCompactPill(
                text = if (cancelling) "取消中…" else "取消",
                enabled = !cancelling,
                onClick = onCancel,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 12.dp, top = 44.dp),
            )
        }

        if (running) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                        ),
                    )
                    .padding(
                        start = if (showStart) 88.dp else 16.dp,
                        end = 16.dp,
                        top = 34.dp,
                        bottom = 14.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val current = progress?.takeIf { it.max > 0 }
                if (current != null) {
                    LinearProgressIndicator(
                        progress = {
                            (current.value.toFloat() / current.max).coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.24f),
                    )
                    Text(
                        "节点 ${current.node ?: "-"} · ${current.value}/${current.max}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.24f),
                    )
                    Text(
                        if (submitting) "正在提交工作流…" else "等待 ComfyUI 开始…",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        val pill = RoundedCornerShape(999.dp)
        val darkPreview = com.aico.mobile.ui.theme.AicoThemeState.mode ==
            com.aico.mobile.ui.theme.AicoThemeMode.Dark
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            Row(
                modifier = Modifier
                    .clip(pill)
                    .background(
                        if (darkPreview) Color.Black.copy(alpha = 0.38f)
                        else Color.White.copy(alpha = 0.82f),
                    )
                    .border(
                        1.dp,
                        if (darkPreview) Color.Transparent else AicoContentBorder,
                        pill,
                    )
                    .clickable(onClick = onSwitchWorkflow)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    workflowName,
                    color = if (darkPreview) Color.White else AicoText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    Icons.Outlined.ExpandMore,
                    contentDescription = "切换工作流",
                    tint = if (darkPreview) Color.White.copy(alpha = 0.75f) else AicoMuted,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        job?.error?.let { message ->
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.66f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (showStart) {
            val active = job?.status?.isActive == true
            val circleShape = CircleShape
            PressableBox(
                onClick = { if (active) onCancel() else onStart() },
                enabled = !submitting && !cancelling,
                shape = circleShape,
                pressedScale = 0.93f,
                showOverlay = false,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(circleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    AicoSuccess.copy(alpha = 0.92f),
                                    AicoSuccess.copy(alpha = 0.55f),
                                ),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.32f), circleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        submitting || cancelling -> CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.2.dp,
                            color = AicoOnAccent,
                        )
                        active -> Icon(
                            Icons.Filled.Stop,
                            contentDescription = "停止生成",
                            tint = AicoOnAccent,
                            modifier = Modifier.size(24.dp),
                        )
                        else -> Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "开始生成",
                            tint = AicoOnAccent,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveJobCard(
    job: ComfyJob,
    progress: ComfyProgress?,
    cancelling: Boolean,
    onCancel: () -> Unit,
    onOpenResult: (List<ComfyResult>, Int) -> Unit,
) {
    ComfyCard(
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("生成任务", color = AicoText, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            StatusPill(job.status.label(), job.status.color())
        }
        Text(
            job.workflowName,
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (job.status.isActive) {
            val activeProgress = progress?.takeIf { it.max > 0 }
            if (activeProgress != null) {
                LinearProgressIndicator(
                    progress = {
                        (activeProgress.value.toFloat() / activeProgress.max).coerceIn(0f, 1f)
                    },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = AicoText,
                    trackColor = AicoBorder,
                )
                Text(
                    "节点 ${activeProgress.node ?: "-"} · ${activeProgress.value}/${activeProgress.max}",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = AicoText,
                    trackColor = AicoBorder,
                )
            }
        }
        if (job.status == com.aico.mobile.data.comfyui.ComfyJobStatus.Cancelled) {
            Text("任务已取消，可以调整参数后重新生成。", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        }
        job.error?.let { message ->
            Text(message, color = AicoDanger, style = MaterialTheme.typography.bodySmall)
        }
        if (job.results.isNotEmpty()) {
            job.results.chunked(2).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(AicoGridGap)) {
                    rowItems.forEach { result ->
                        val index = job.results.indexOf(result)
                        ResultThumb(
                            result = result,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenResult(job.results, index) },
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (job.status.isActive) {
            ComfyDangerButton(
                text = "取消任务",
                onClick = onCancel,
                enabled = !cancelling,
                loading = cancelling,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ResultThumb(
    result: ComfyResult,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        PressableBox(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = RoundedCornerShape(AicoRadiusImage),
        ) {
            if (result.localPath.isNotBlank()) {
                AsyncImage(
                    model = File(result.localPath),
                    contentDescription = result.filename,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize().background(AicoBorder)) {
                    Text(
                        "无本地文件",
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
        Text(
            result.filename,
            color = AicoText,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (result.localPath.isNotBlank()) {
            Text(
                result.localPath,
                color = AicoMuted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ImageSlots(
    slots: List<com.aico.mobile.data.comfyui.ImageSlot>,
    picked: Map<String, PickedImage>,
    readingSlot: String?,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    ComfyCard(
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("参考图", color = AicoText, style = MaterialTheme.typography.titleSmall)
        Text(
            "不选择时沿用工作流里保存的原图。",
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
        )
        // Same tile recipe as the Aico composer's pending-image strip.
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            slots.forEach { slot ->
                val image = picked[slot.nodeId]
                Column(horizontalAlignment = Alignment.Start) {
                    Box(Modifier.size(56.dp)) {
                        if (image != null) {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clickable { onRemove(slot.nodeId) },
                            ) {
                                AsyncImage(
                                    model = image.uri ?: image.bytes,
                                    contentDescription = "移除图片",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(AicoRadiusImage))
                                        .border(1.dp, AicoBorder, RoundedCornerShape(AicoRadiusImage)),
                                )
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(17.dp)
                                        .background(Color.Black.copy(alpha = 0.62f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Outlined.Close,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp),
                                    )
                                }
                            }
                        } else {
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(AicoRadiusImage))
                                    .background(AicoGlassCardTint)
                                    .border(1.dp, AicoBorder, RoundedCornerShape(AicoRadiusImage))
                                    .clickable(enabled = readingSlot == null) { onPick(slot.nodeId) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (readingSlot == slot.nodeId) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = AicoMuted,
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.Add,
                                        contentDescription = "添加${slot.label}",
                                        tint = AicoText,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (slots.size > 1) {
                        Text(
                            slot.label,
                            color = AicoMuted,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(56.dp).padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyModels(
    models: List<com.aico.mobile.data.comfyui.ModelField>,
    loras: List<com.aico.mobile.data.comfyui.LoraField>,
    onOpenModels: () -> Unit,
) {
    ComfyCard(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("模型与 LoRA", color = AicoText, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            Text(
                "模型和采样",
                color = AicoMuted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenModels)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        if (models.isEmpty() && loras.isEmpty()) {
            Text("这个工作流没有识别到模型或 LoRA 节点。", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        } else {
            models.forEach { model ->
                ReadOnlyLine(model.label, model.currentValue.fieldText())
            }
            loras.forEach { lora ->
                val strength = lora.strengthModel?.let { " · 权重 ${it.currentValue.fieldText()}" }.orEmpty()
                ReadOnlyLine(lora.label, lora.currentValue.fieldText() + strength)
            }
        }
        Text(
            "模型选择请在「模型和采样」页调整；LoRA 按工作流默认值运行。",
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun ReadOnlyLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            label,
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(end = 10.dp, top = 2.dp),
        )
        Text(
            value,
            color = AicoText,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun GenericSection(
    fields: List<FieldRef>,
    extras: Map<String, String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onValueChange: (String, String) -> Unit,
) {
    ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "高级参数",
                color = AicoText,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                "${fields.size} 项",
                color = AicoMuted,
                style = MaterialTheme.typography.labelSmall,
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "收起高级参数" else "展开高级参数",
                tint = AicoMuted,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
                    .rotate(if (expanded) 180f else 0f),
            )
        }
        if (expanded) {
            if (fields.isEmpty()) {
                Text("这个工作流没有额外的可编辑参数。", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
            } else {
                fields.forEach { field ->
                    OutlinedTextField(
                        value = extras[field.key] ?: field.currentValue.fieldText(),
                        onValueChange = { onValueChange(field.key, it) },
                        label = { Text(field.label) },
                        singleLine = field.kind != FieldKind.TEXT,
                        keyboardOptions = when (field.kind) {
                            FieldKind.INT -> KeyboardOptions(keyboardType = KeyboardType.Number)
                            FieldKind.FLOAT -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            else -> KeyboardOptions.Default
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreSettingsEntry(
    size: String?,
    batch: String?,
    seed: String?,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val summary = listOfNotNull(
        size?.takeIf { it.isNotBlank() }?.let { "$it 像素" },
        batch?.takeIf { it.isNotBlank() }?.let { "$it 张" },
        seed?.takeIf { it.isNotBlank() }?.let { "种子 $it" },
    ).joinToString(" · ").ifBlank { "尺寸、张数与种子" }
    ComfyCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Tune,
                contentDescription = null,
                tint = AicoText,
                modifier = Modifier.size(20.dp),
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("更多设置", color = AicoText, style = MaterialTheme.typography.titleSmall)
                Text(
                    summary,
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) "收起更多设置" else "展开更多设置",
                tint = AicoMuted,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 180f else 0f),
            )
        }
    }
}

private data class SizePreset(val label: String, val width: Int, val height: Int)

private val SizePresets = listOf(
    SizePreset("512 × 512", 512, 512),
    SizePreset("768 × 768", 768, 768),
    SizePreset("1024 × 1024", 1024, 1024),
    SizePreset("832 × 1216", 832, 1216),
    SizePreset("1216 × 832", 1216, 832),
    SizePreset("1024 × 1536", 1024, 1536),
    SizePreset("1536 × 1024", 1536, 1024),
    SizePreset("1152 × 1728", 1152, 1728),
    SizePreset("1728 × 1152", 1728, 1152),
    SizePreset("768 × 1344", 768, 1344),
    SizePreset("1344 × 768", 1344, 768),
    SizePreset("896 × 1152", 896, 1152),
    SizePreset("1152 × 896", 1152, 896),
)

@Composable
private fun QuickParamsRow(
    sizeLabel: String?,
    batchLabel: String?,
    seedLabel: String?,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val labels = listOfNotNull(sizeLabel, batchLabel, seedLabel)
        .ifEmpty { listOf("参数设置") }
    Row(
        Modifier
            .fillMaxWidth()
            .height(AicoButtonTokens.InlineHeight)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(AicoButtonTokens.ActionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEach { label ->
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AicoGlassCardTint)
                    .border(1.dp, AicoContentBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = AicoText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            Icons.Outlined.ExpandMore,
            contentDescription = if (expanded) "收起参数" else "展开参数",
            tint = AicoMuted,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (expanded) 180f else 0f),
        )
    }
}

@Composable
private fun MoreSettingsContent(
    definition: WorkflowDefinition,
    width: String,
    height: String,
    batch: String,
    seed: String,
    seedLocked: Boolean,
    customSize: Boolean,
    loras: List<com.aico.mobile.data.comfyui.LoraField>,
    loraState: Map<String, LoraUiState>,
    loraOptions: Map<String, List<String>>,
    onWidthChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onBatchChange: (String) -> Unit,
    onSeedChange: (String) -> Unit,
    onSeedLockedChange: (Boolean) -> Unit,
    onCustomSizeChange: (Boolean) -> Unit,
    onLoraChange: (String, LoraUiState) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
            if (definition.size != null || definition.batch != null) {
                ComfyCard(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("尺寸与张数", color = AicoText, style = MaterialTheme.typography.titleSmall)
                    if (definition.size != null) {
                        val preset = SizePresets.firstOrNull {
                            it.width.toString() == width.trim() && it.height.toString() == height.trim()
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ComfySelect(
                                value = if (customSize) "自定义" else preset?.label ?: "自定义",
                                options = SizePresets.map { it.label },
                                onValueChange = { label ->
                                    SizePresets.firstOrNull { it.label == label }?.let { picked ->
                                        onWidthChange(picked.width.toString())
                                        onHeightChange(picked.height.toString())
                                        onCustomSizeChange(false)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            CompactPillAction(
                                text = "自定义",
                                selected = customSize,
                                onClick = { onCustomSizeChange(!customSize) },
                            )
                        }
                        if (customSize) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumberField("宽度", width, onWidthChange, Modifier.weight(1f))
                                NumberField("高度", height, onHeightChange, Modifier.weight(1f))
                            }
                        }
                    }
                    if (definition.batch != null) {
                        Text("张数", color = AicoMuted, style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (1..8).forEach { count ->
                                val selected = batch.trim() == count.toString()
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) AicoAccent else AicoGlassCardTint,
                                        )
                                        .clickable { onBatchChange(count.toString()) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        count.toString(),
                                        color = if (selected) AicoOnAccent else AicoText,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                        Text(
                            "共 ${batch.trim().ifBlank { "1" }} 张",
                            color = AicoMuted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }

            if (definition.seed != null) {
                ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("种子", color = AicoText, style = MaterialTheme.typography.titleSmall)
                    Text("种子值", color = AicoMuted, style = MaterialTheme.typography.labelMedium)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = seed,
                            onValueChange = onSeedChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        CompactPillAction(
                            text = "随机",
                            onClick = {
                                onSeedChange(Random.nextLong(0L, Long.MAX_VALUE).toString())
                                onSeedLockedChange(false)
                            },
                        )
                        CompactPillAction(
                            text = "固定",
                            selected = seedLocked,
                            onClick = { onSeedLockedChange(true) },
                        )
                    }
                }
            }

            if (loras.isNotEmpty()) {
                ComfyCard(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("LoRA", color = AicoText, style = MaterialTheme.typography.titleSmall)
                    loras.forEach { lora ->
                        val state = loraState[lora.nodeId] ?: LoraUiState(
                            name = lora.currentValue.fieldText(),
                        )
                        val options = loraOptions[lora.nodeId].orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (lora.label.equals("LoRA", ignoreCase = true)) {
                                        "LoRA ${lora.nodeId}"
                                    } else {
                                        lora.label
                                    },
                                    color = AicoText,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Switch(
                                    checked = state.enabled,
                                    onCheckedChange = {
                                        onLoraChange(lora.nodeId, state.copy(enabled = it))
                                    },
                                )
                            }
                            if (options.isEmpty()) {
                                OutlinedTextField(
                                    value = state.name,
                                    onValueChange = {
                                        onLoraChange(lora.nodeId, state.copy(name = it))
                                    },
                                    singleLine = true,
                                    label = { Text("LoRA 文件") },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                ComfySelect(
                                    value = state.name,
                                    options = options,
                                    onValueChange = {
                                        onLoraChange(lora.nodeId, state.copy(name = it))
                                    },
                                    label = "LoRA 文件",
                                    placeholder = lora.currentValue.fieldText(),
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = state.strength,
                                    onValueChange = {
                                        onLoraChange(lora.nodeId, state.copy(strength = it))
                                    },
                                    singleLine = true,
                                    label = { Text("模型权重") },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                if (lora.strengthClip != null) {
                                    OutlinedTextField(
                                        value = state.clipStrength,
                                        onValueChange = {
                                            onLoraChange(
                                                lora.nodeId,
                                                state.copy(clipStrength = it),
                                            )
                                        },
                                        singleLine = true,
                                        label = { Text("CLIP 权重") },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Decimal,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "关闭会用 0 权重屏蔽该 LoRA；留空则沿用工作流默认值。",
                        color = AicoMuted,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
}

@Composable
private fun CompactPillAction(
    text: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    Box(
        Modifier
            .clip(AicoShapePill)
            .background(if (selected) AicoText else AicoGlassCardTint)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) AicoOnPrimary else AicoText,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun OptionField(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        FieldLabel(label)
        Spacer(Modifier.height(6.dp))
        if (options.isEmpty()) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        value.ifBlank { "选择$label" },
                        color = AicoText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        Icons.Outlined.ExpandMore,
                        contentDescription = "展开$label",
                        tint = AicoMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = AicoContentField,
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    border = null,
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                onValueChange(option)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
    }
}
