package com.aico.mobile.ui.comfyui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyWorkflow
import com.aico.mobile.data.comfyui.FieldRef
import com.aico.mobile.data.comfyui.ModelField
import com.aico.mobile.data.comfyui.WorkflowDefinition
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import java.util.Locale

@Composable
fun ComfyModelsScreen(
    graph: AppGraph,
    onOpenLibrary: () -> Unit,
    onOpenGenerate: () -> Unit,
) {
    val workflow by graph.comfy.selected.collectAsStateWithLifecycle()

    if (workflow == null) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = comfyTopInset(), bottom = ComfyBottomSpace),
            verticalArrangement = Arrangement.Center,
        ) {
            ComfyEmptyState(
                icon = Icons.Outlined.Storage,
                title = "还没有可用的模型信息",
                message = "先选择一个 API 工作流，这里会列出它使用的模型，并允许切换主模型和 VAE。",
                primaryLabel = "去工作流库",
                onPrimary = onOpenLibrary,
            )
        }
        return
    }

    val current = workflow!!
    val definition = current.definition
    var section by rememberSaveable(current.id) { mutableStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var savingKey by remember(current.id) { mutableStateOf<String?>(null) }

    // Per-field lazy cache: object_info is only fetched once per workflow screen.
    val options = remember(current.id) { mutableStateMapOf<String, List<String>>() }
    val loadingOptions = remember(current.id) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(current.id) {
        definition.models.forEach { field ->
            if (options.containsKey(field.key)) return@forEach
            loadingOptions[field.key] = true
            options[field.key] = graph.comfy.objectInfoOptions(field.classType, field.inputName)
            loadingOptions[field.key] = false
        }
    }

    fun chooseModel(model: ModelField, value: String) {
        if (savingKey != null) return
        scope.launch {
            savingKey = model.key
            val latest = graph.comfy.selected.value ?: current
            graph.comfy.updateWorkflow(latest.withModelValue(model, value)).fold(
                onSuccess = {},
                onFailure = { failure ->
                    Toast.makeText(
                        context,
                        failure.comfyMessage("保存模型选择失败"),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
            savingKey = null
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ComfyContentPadding,
                end = ComfyContentPadding,
                top = comfyTopInset(),
                bottom = ComfyBottomSpace + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ComfyPageTitle(
                    title = "工作流参数",
                    subtitle = "当前工作流：${current.name} · 自动保存",
                )
            }
            item(key = "segments") {
                ParamSegmentRow(
                    selected = section,
                    onSelect = { section = it },
                )
            }
            when (section) {
                0 -> {
                    if (definition.models.isEmpty()) {
                        item(key = "models-empty") {
                            ComfyCard {
                                Text("没有可选的模型", color = AicoText, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "这个工作流没有可识别的主模型或 VAE 节点。",
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                ComfySecondaryButton(
                                    text = "去工作流库",
                                    onClick = onOpenLibrary,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        item(key = "models") {
                            ModelSection(
                                models = definition.models,
                                options = options,
                                loadingOptions = loadingOptions,
                                savingKey = savingKey,
                                onSelect = { model, value -> chooseModel(model, value) },
                            )
                        }
                    }
                }
                1 -> {
                    if (current.hasSamplingFields()) {
                        item(key = "sampling") {
                            SamplingSection(graph = graph, workflow = current)
                        }
                    } else {
                        item(key = "sampling-empty") {
                            ComfyCard {
                                Text("没有采样参数", color = AicoText, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "这个工作流没有可识别的 steps / cfg / sampler 节点。",
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
                else -> {
                    item(key = "loras") {
                        LoraSection(definition)
                    }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to AicoBackground.copy(alpha = 0.86f),
                        1f to AicoBackground,
                    ),
                ),
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 84.dp),
            ) {
                ComfyPrimaryButton(
                    text = "去生成",
                    onClick = onOpenGenerate,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                )
            }
        }
    }
}

@Composable
private fun ParamSegmentRow(selected: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("模型", "采样", "高级")
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            Box(
                Modifier
                    .weight(1f)
                    .height(AicoButtonTokens.InlineHeight)
                    .clip(shape)
                    .background(if (selected == index) AicoText else AicoGlassCardTint)
                    .border(1.dp, if (selected == index) AicoText else AicoGlassBorder, shape)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected == index) AicoOnPrimary else AicoText,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun SamplingSection(graph: AppGraph, workflow: ComfyWorkflow) {
    val definition = workflow.definition
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var stepsText by rememberSaveable(workflow.id) {
        mutableStateOf(definition.steps?.currentValue?.fieldText().orEmpty())
    }
    var cfgText by rememberSaveable(workflow.id) {
        mutableStateOf(definition.cfg?.currentValue?.fieldText().orEmpty())
    }
    var samplerText by rememberSaveable(workflow.id) {
        mutableStateOf(definition.sampler?.currentValue?.fieldText().orEmpty())
    }
    var schedulerText by rememberSaveable(workflow.id) {
        mutableStateOf(definition.scheduler?.currentValue?.fieldText().orEmpty())
    }
    var samplerOptions by remember(workflow.id) { mutableStateOf<List<String>>(emptyList()) }
    var schedulerOptions by remember(workflow.id) { mutableStateOf<List<String>>(emptyList()) }
    var refreshTick by remember(workflow.id) { mutableIntStateOf(0) }

    LaunchedEffect(workflow.id, refreshTick) {
        definition.sampler?.let {
            samplerOptions = graph.comfy.objectInfoOptions(it.classType, it.inputName)
        }
        definition.scheduler?.let {
            schedulerOptions = graph.comfy.objectInfoOptions(it.classType, it.inputName)
        }
    }

    fun commit(field: FieldRef?, value: JsonPrimitive) {
        if (field == null) return
        scope.launch {
            val latest = graph.comfy.selected.value ?: workflow
            graph.comfy.updateWorkflow(latest.withFieldValue(field, value)).onFailure { failure ->
                Toast.makeText(
                    context,
                    failure.comfyMessage("保存采样参数失败"),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    fun restoreDefaults() {
        val defaults = workflow.samplingDefaults ?: return
        defaults.steps?.let {
            stepsText = it.fieldText()
            commit(definition.steps, it as? JsonPrimitive ?: return@let)
        }
        defaults.cfg?.let {
            cfgText = it.fieldText()
            commit(definition.cfg, it as? JsonPrimitive ?: return@let)
        }
        defaults.sampler?.let {
            samplerText = it.fieldText()
            commit(definition.sampler, it as? JsonPrimitive ?: return@let)
        }
        defaults.scheduler?.let {
            schedulerText = it.fieldText()
            commit(definition.scheduler, it as? JsonPrimitive ?: return@let)
        }
    }

    val cfgValue = cfgText.toDoubleOrNull()
    val cfgMax = maxOf(20f, (cfgValue ?: 0.0).toFloat() + 1f)

    ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("参数", color = AicoText, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { refreshTick += 1 }) {
                Icon(
                    Icons.Outlined.Refresh,
                    contentDescription = "刷新采样参数",
                    tint = AicoMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        definition.steps?.let { field ->
            Text("采样 · steps", color = AicoMuted, style = MaterialTheme.typography.labelMedium)
            OutlinedTextField(
                value = stepsText,
                onValueChange = { stepsText = it.filter { ch -> ch.isDigit() } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (!state.isFocused) {
                            stepsText.toIntOrNull()?.let { commit(field, JsonPrimitive(it)) }
                        }
                    },
            )
        }
        definition.cfg?.let { field ->
            Text("采样 · cfg", color = AicoMuted, style = MaterialTheme.typography.labelMedium)
            ComfySlider(
                value = (cfgValue ?: 0.0).toFloat(),
                onValueChange = { cfgText = String.format(Locale.US, "%.1f", it) },
                onValueChangeFinished = {
                    cfgText.toDoubleOrNull()?.let { commit(field, JsonPrimitive(it)) }
                },
                valueRange = 0f..cfgMax,
            )
            OutlinedTextField(
                value = cfgText,
                onValueChange = { cfgText = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { state ->
                        if (!state.isFocused) {
                            cfgText.toDoubleOrNull()?.let { commit(field, JsonPrimitive(it)) }
                        }
                    },
            )
        }
        definition.sampler?.let { field ->
            ComfySelect(
                value = samplerText,
                options = samplerOptions,
                onValueChange = {
                    samplerText = it
                    commit(field, JsonPrimitive(it))
                },
                label = "采样 · sampler_name",
                placeholder = samplerText.ifBlank { "选择采样器" },
                emptyText = "未加载采样器列表",
            )
        }
        definition.scheduler?.let { field ->
            ComfySelect(
                value = schedulerText,
                options = schedulerOptions,
                onValueChange = {
                    schedulerText = it
                    commit(field, JsonPrimitive(it))
                },
                label = "采样 · scheduler",
                placeholder = schedulerText.ifBlank { "选择调度器" },
                emptyText = "未加载调度器列表",
            )
        }
        ComfySecondaryButton(
            text = "恢复导入时默认值",
            onClick = { restoreDefaults() },
            enabled = workflow.samplingDefaults != null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ComfySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(valueRange) {
                val thumbRadius = 9.dp.toPx()
                val travel = (size.width - thumbRadius * 2).coerceAtLeast(1f)
                fun update(x: Float) {
                    val next = ((x - thumbRadius) / travel).coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + span * next)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    update(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            update(change.position.x)
                            change.consume()
                        } else {
                            currentOnFinished()
                            break
                        }
                    }
                }
            },
    ) {
        val thumbRadius = 9.dp.toPx()
        val travel = (size.width - thumbRadius * 2).coerceAtLeast(1f)
        val centerY = size.height / 2f
        val trackHeight = 6.dp.toPx()
        val thumbX = thumbRadius + travel * fraction
        drawRoundRect(
            color = AicoCard,
            topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
            size = Size(travel, trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f),
        )
        drawRoundRect(
            color = AicoText,
            topLeft = Offset(thumbRadius, centerY - trackHeight / 2f),
            size = Size((thumbX - thumbRadius).coerceAtLeast(0f), trackHeight),
            cornerRadius = CornerRadius(trackHeight / 2f),
        )
        drawCircle(color = AicoSurface, radius = thumbRadius, center = Offset(thumbX, centerY))
        drawCircle(
            color = AicoText,
            radius = thumbRadius,
            center = Offset(thumbX, centerY),
            style = Stroke(1.5.dp.toPx()),
        )
    }
}

@Composable
private fun ModelSection(
    models: List<ModelField>,
    options: Map<String, List<String>>,
    loadingOptions: Map<String, Boolean>,
    savingKey: String?,
    onSelect: (ModelField, String) -> Unit,
) {
    ComfyCard(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("模型 / VAE", color = AicoText, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            if (savingKey != null) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = AicoMuted,
                )
                Text(
                    "保存中…",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        models.forEach { model ->
            val fieldOptions = options[model.key].orEmpty()
            val loading = loadingOptions[model.key] == true || savingKey == model.key
            val enabled = savingKey == null && !loading && fieldOptions.isNotEmpty()
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                ComfySelect(
                    value = model.currentValue.fieldText(),
                    options = fieldOptions,
                    onValueChange = { value -> onSelect(model, value) },
                    label = model.label,
                    placeholder = model.currentValue.fieldText(),
                    enabled = enabled,
                    loading = loading,
                    emptyText = if (loadingOptions[model.key] == false) {
                        "无法获取模型列表"
                    } else {
                        "正在读取模型列表"
                    },
                )
                Text(
                    "节点 ${model.nodeId} · ${model.classType}",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        Text(
            "选择会立即写入当前工作流，下一次生成直接使用。",
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun LoraSection(definition: WorkflowDefinition) {
    ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("LoRA", color = AicoText, style = MaterialTheme.typography.titleSmall)
        if (definition.loras.isEmpty()) {
            Text(
                "这个工作流没有可识别的 LoRA 节点。",
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            definition.loras.forEach { lora ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(lora.label, color = AicoText, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        lora.currentValue.fieldText(),
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val weights = listOfNotNull(
                        lora.strengthModel?.let { "模型权重 ${it.currentValue.fieldText()}" },
                        lora.strengthClip?.let { "CLIP 权重 ${it.currentValue.fieldText()}" },
                    )
                    if (weights.isNotEmpty()) {
                        Text(
                            weights.joinToString(" · "),
                            color = AicoMuted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Text(
                "在生成页的「更多设置」里可以开关 LoRA、换文件并调整权重。",
                color = AicoMuted,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}
