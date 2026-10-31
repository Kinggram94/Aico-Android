package com.aico.mobile.ui.redesign.comfy

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoFieldShape
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.ComfyEditorState
import com.aico.mobile.ui.redesign.ComfyOptionState
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.aico.mobile.data.comfyui.FieldKind
import com.aico.mobile.data.comfyui.LoraSetting
import com.kyant.backdrop.Backdrop
import kotlinx.serialization.json.contentOrNull

@Composable
fun ComfyWorkflowRealLibraryScreen(
    backdrop: Backdrop?,
    workflows: List<com.aico.mobile.data.comfyui.ComfyWorkflowSummary>,
    selectedId: String?,
    notice: String?,
    onMenu: () -> Unit,
    onSelect: (String) -> Unit,
    onDelete: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDuplicate: (String) -> Unit,
    onExport: (String) -> Unit,
    onRestore: (String) -> Unit,
    onImport: (android.net.Uri) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("全部") }
    var renameTarget by remember { mutableStateOf<com.aico.mobile.data.comfyui.ComfyWorkflowSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImport) }
    val visible = workflows.filter {
        (query.isBlank() || it.name.contains(query, ignoreCase = true)) &&
            (filter == "全部" || (filter == "内置" && it.builtin) || (filter == "自定义" && !it.builtin))
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = "工作流",
            backdrop = backdrop,
            onMenu = onMenu,
            actionIcon = Icons.Outlined.UploadFile,
            actionDescription = "导入工作流",
            onAction = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
        )
        SearchField(query) { query = it }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("全部", "内置", "自定义").forEach { label ->
                ChoiceChip(label, filter == label) { filter = label }
            }
        }
        LazyColumn(
            Modifier
                .weight(1f)
                .navigationBarsPadding(),
        ) {
            items(visible, key = { it.id }) { workflow ->
                WorkflowSummaryRow(
                    workflow = workflow,
                    selected = workflow.id == selectedId,
                    onClick = { onSelect(workflow.id) },
                    onRename = {
                        renameTarget = workflow
                        renameText = workflow.name
                    },
                    onDuplicate = { onDuplicate(workflow.id) },
                    onExport = { onExport(workflow.id) },
                    onDelete = { onDelete(workflow.id) },
                    onRestore = { onRestore(workflow.id) },
                )
            }
            if (visible.isEmpty()) {
                item {
                    Text(
                        if (workflows.isEmpty()) {
                            "还没有工作流。点击右上角导入 ComfyUI API JSON。"
                        } else {
                            "没有匹配的工作流"
                        },
                        modifier = Modifier.padding(AicoSpacing.screen),
                        color = colors.secondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
        notice?.let {
            Text(
                it,
                modifier = Modifier.padding(horizontal = AicoSpacing.screen),
                color = colors.secondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AicoSpacing.screen, vertical = 10.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(AicoPillShape)
                    .background(colors.accent)
                    .clickable {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    Icons.Outlined.UploadFile,
                    null,
                    tint = Color.White,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(19.dp),
                )
                Text("导入 API JSON", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    renameTarget?.let { target ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("重命名工作流") },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        if (renameText.isNotBlank()) {
                            onRename(target.id, renameText)
                        }
                        renameTarget = null
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { renameTarget = null }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
fun ComfyWorkflowRealEditorScreen(
    backdrop: Backdrop?,
    workflow: com.aico.mobile.data.comfyui.ComfyWorkflow?,
    connectionUrl: String,
    editor: ComfyEditorState,
    options: ComfyOptionState,
    notice: String?,
    progress: com.aico.mobile.data.comfyui.ComfyProgress?,
    onMenu: () -> Unit,
    onServers: () -> Unit,
    onEditorChange: (ComfyEditorState) -> Unit,
    onSetImage: (String, android.net.Uri) -> Unit,
    onClearImage: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var tab by rememberSaveable { mutableStateOf("基本") }
    var imageSlot by rememberSaveable { mutableStateOf<String?>(null) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        imageSlot?.let { slot ->
            uri?.let { value -> onSetImage(slot, value) }
        }
        imageSlot = null
    }
    val definition = workflow?.definition

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = workflow?.name ?: "工作流",
            backdrop = backdrop,
            onMenu = onMenu,
        )
        if (connectionUrl.isBlank()) {
            EmptyConnectionCard(onServers, Modifier.weight(1f))
            return@Column
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = AicoSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            listOf("基本", "模型", "高级").forEach { label ->
                EditorTab(label, tab == label) { tab = label }
            }
        }
        SectionDivider()
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AicoSpacing.screen),
        ) {
            if (definition == null) {
                Text(
                    "请先选择工作流",
                    modifier = Modifier.padding(vertical = 20.dp),
                    color = colors.secondary,
                    fontSize = 14.sp,
                )
            } else {
                when (tab) {
                    "基本" -> {
                        FieldLabel("正向提示词", null)
                        PromptInput(editor.prompt, minHeight = 70.dp) { value ->
                            onEditorChange(editor.copy(prompt = value))
                        }
                        FieldLabel("负向提示词", null, top = 15.dp)
                        PromptInput(editor.negative, minHeight = 50.dp) { value ->
                            onEditorChange(editor.copy(negative = value))
                        }
                        if (definition.size != null) {
                            FieldLabel("画面尺寸", "${editor.width ?: "-"} × ${editor.height ?: "-"}", top = 15.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                listOf("1:1" to (1024 to 1024), "4:3" to (1280 to 960), "3:4" to (960 to 1280), "16:9" to (1536 to 864)).forEach { (label, value) ->
                                    ChoiceChip(label, editor.width == value.first && editor.height == value.second) {
                                        onEditorChange(editor.copy(width = value.first, height = value.second))
                                    }
                                }
                            }
                        }
                        if (definition.seed != null) {
                            FieldLabel("随机种子", null, top = 15.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextFieldSmall(editor.seed?.toString() ?: "随机", Modifier.weight(1f)) { text ->
                                    onEditorChange(editor.copy(seed = text.toLongOrNull()))
                                }
                                SecondarySmallButton("随机") {
                                    onEditorChange(editor.copy(seed = (0L..Int.MAX_VALUE.toLong()).random()))
                                }
                            }
                        }
                        if (definition.steps != null) {
                            ValueSlider("采样步数", (editor.steps ?: 20).toFloat(), 1f..60f, (editor.steps ?: 20).toString()) {
                                onEditorChange(editor.copy(steps = it.toInt()))
                            }
                        }
                        if (definition.cfg != null) {
                            ValueSlider("CFG Scale", (editor.cfg ?: 7f).toFloat(), 1f..20f, String.format("%.1f", editor.cfg ?: 7.0)) {
                                onEditorChange(editor.copy(cfg = it.toDouble()))
                            }
                        }
                    }

                    "模型" -> {
                        definition.models.forEach { field ->
                            FieldLabel(field.label, null, top = 14.dp)
                            ComboField(
                                value = editor.models[field.key].orEmpty(),
                                values = options.options[field.key].orEmpty(),
                                loading = options.loading,
                                onSelect = { value ->
                                    onEditorChange(editor.copy(models = editor.models + (field.key to value)))
                                },
                            )
                        }
                        definition.loras.forEach { lora ->
                            val setting = editor.loras[lora.nodeId] ?: LoraSetting()
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .padding(top = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(lora.label, color = colors.text, fontSize = 14.sp)
                                    Text(
                                        lora.currentValue.primitiveText(),
                                        color = colors.secondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = setting.enabled,
                                    onCheckedChange = { enabled ->
                                        onEditorChange(editor.copy(loras = editor.loras + (lora.nodeId to setting.copy(enabled = enabled))))
                                    },
                                )
                            }
                            ComboField(
                                value = lora.currentValue.primitiveText(),
                                values = options.options["${lora.nodeId}/${lora.inputName}"].orEmpty(),
                                loading = options.loading,
                                enabled = setting.enabled,
                                onSelect = { value ->
                                    onEditorChange(editor.copy(models = editor.models + ("${lora.nodeId}/${lora.inputName}" to value)))
                                },
                            )
                            if (lora.strengthModel != null) {
                                ValueSlider(
                                    label = "强度",
                                    value = (setting.strength ?: 1.0).toFloat(),
                                    range = 0f..1.5f,
                                    valueLabel = String.format("%.2f", setting.strength ?: 1.0),
                                    onValueChange = { value ->
                                        onEditorChange(editor.copy(loras = editor.loras + (lora.nodeId to setting.copy(enabled = true, strength = value.toDouble()))))
                                    },
                                )
                            }
                        }
                    }

                    else -> {
                        definition.images.forEach { slot ->
                            FieldLabel(slot.label, null, top = 14.dp)
                            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                SecondarySmallButton(if (editor.images[slot.nodeId] != null) "替换" else "选择") {
                                    imageSlot = slot.nodeId
                                    imagePicker.launch(
                                        androidx.activity.result.PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                }
                                if (editor.images[slot.nodeId] != null) {
                                    SecondarySmallButton("清除") { onClearImage(slot.nodeId) }
                                }
                            }
                        }
                        definition.generic.forEach { field ->
                            FieldLabel(field.label, null, top = 14.dp)
                            GenericField(
                                field = field,
                                values = options.options[field.key].orEmpty(),
                                onText = { text ->
                                    onEditorChange(editor.copy(extra = editor.extra + (field.key to primitiveFor(field.kind, text))))
                                },
                            )
                        }
                    }
                }
            }
            notice?.let {
                Text(
                    it,
                    modifier = Modifier.padding(top = 14.dp),
                    color = colors.secondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
        progress?.let { value ->
            Text(
                "采样中 ${value.value} / ${value.max}",
                modifier = Modifier.padding(horizontal = AicoSpacing.screen),
                color = colors.secondary,
                fontSize = 12.sp,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AicoSpacing.screen, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrimaryButton(
                label = "生成",
                modifier = Modifier.weight(1f),
                enabled = workflow != null && connectionUrl.isNotBlank(),
                onClick = onSubmit,
            )
            if (progress != null) {
                SecondaryButtonFull("取消", onCancel)
            }
        }
    }
}

@Composable
private fun WorkflowSummaryRow(
    workflow: com.aico.mobile.data.comfyui.ComfyWorkflowSummary,
    selected: Boolean,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onRestore: () -> Unit,
) {
    val colors = LocalAicoColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = AicoSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) colors.accent else colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
            } else {
                Text("W", color = colors.secondary, fontSize = 14.sp)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(workflow.name, color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                listOfNotNull(
                    if (workflow.builtin) "内置" else "自定义",
                    if (workflow.hasPositive) "正向" else null,
                    if (workflow.imageCount > 0) "参考图 ${workflow.imageCount}" else null,
                ).joinToString(" · "),
                color = colors.secondary,
                fontSize = 12.sp,
            )
        }
        Box {
            Icon(
                Icons.Outlined.MoreHoriz,
                contentDescription = "工作流操作",
                tint = colors.secondary,
                modifier = Modifier
                    .clickable { menuExpanded = true }
                    .padding(8.dp)
                    .size(18.dp),
            )
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("重命名") },
                    onClick = {
                        menuExpanded = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text("复制为自定义") },
                    onClick = {
                        menuExpanded = false
                        onDuplicate()
                    },
                )
                DropdownMenuItem(
                    text = { Text("导出 API JSON") },
                    onClick = {
                        menuExpanded = false
                        onExport()
                    },
                )
                if (workflow.builtin) {
                    DropdownMenuItem(
                        text = { Text("恢复内置模板") },
                        onClick = {
                            menuExpanded = false
                            onRestore()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(if (workflow.builtin) "删除（可恢复）" else "删除") },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AicoSpacing.screen)
            .height(42.dp)
            .clip(AicoPillShape)
            .background(colors.surface)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, null, tint = colors.secondary, modifier = Modifier.size(19.dp))
        Box(Modifier.weight(1f).padding(start = 9.dp)) {
            if (value.isEmpty()) {
                Text("搜索工作流", color = colors.secondary, fontSize = 14.sp)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                cursorBrush = SolidColor(colors.accent),
                singleLine = true,
            )
        }
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = Modifier
            .clip(AicoPillShape)
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        color = if (selected) Color.White else colors.secondary,
        fontSize = 12.sp,
    )
}

@Composable
private fun EditorTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Column(
        Modifier
            .height(40.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            label,
            color = if (selected) colors.text else colors.secondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.height(9.dp))
        Box(
            Modifier
                .size(width = 18.dp, height = 2.dp)
                .background(if (selected) colors.accent else Color.Transparent),
        )
    }
}

@Composable
private fun FieldLabel(
    label: String,
    trailing: String?,
    top: androidx.compose.ui.unit.Dp = 14.dp,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = top, bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = colors.secondary, fontSize = 12.sp)
        trailing?.let { Text(it, color = colors.secondary, fontSize = 12.sp) }
    }
}

@Composable
private fun PromptInput(
    value: String,
    minHeight: androidx.compose.ui.unit.Dp,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(AicoFieldShape)
            .background(colors.field)
            .padding(11.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = colors.text, fontSize = 13.sp, lineHeight = 19.sp),
            cursorBrush = SolidColor(colors.accent),
            maxLines = 6,
        )
    }
}

@Composable
private fun TextFieldSmall(
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Box(
        modifier
            .height(42.dp)
            .clip(AicoFieldShape)
            .background(colors.field)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
        )
    }
}

@Composable
private fun ComboField(
    value: String,
    values: List<String>,
    loading: Boolean,
    enabled: Boolean = true,
    onSelect: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(AicoFieldShape)
                .background(if (enabled) colors.field else colors.raised)
                .clickable(enabled = enabled && values.isNotEmpty()) { expanded = true }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (loading && values.isEmpty()) "加载选项…" else value.ifBlank { "未选择" },
                modifier = Modifier.weight(1f),
                color = colors.text,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                Icons.Outlined.KeyboardArrowDown,
                null,
                tint = colors.secondary,
                modifier = Modifier.size(18.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            values.forEach { option ->
                DropdownMenuItem(
                    leadingIcon = {
                        if (option == value) {
                            Icon(Icons.Outlined.Check, null, tint = colors.accent)
                        }
                    },
                    text = { Text(option) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun GenericField(
    field: com.aico.mobile.data.comfyui.FieldRef,
    values: List<String>,
    onText: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    when (field.kind) {
        FieldKind.BOOLEAN -> {
            val checked = field.currentValue.primitiveText().toBooleanStrictOrNull() ?: false
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(checked.toString(), color = colors.text, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.Switch(checked = checked, onCheckedChange = {
                    onText(it.toString())
                })
            }
        }

        FieldKind.COMBO -> ComboField(
            value = field.currentValue.primitiveText(),
            values = values,
            loading = false,
            onSelect = onText,
        )

        FieldKind.INT, FieldKind.FLOAT -> TextFieldSmall(
            value = field.currentValue.primitiveText(),
        ) { onText(it) }

        else -> TextFieldSmall(field.currentValue.primitiveText()) { onText(it) }
    }
}

@Composable
private fun ValueSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    val colors = LocalAicoColors.current
    Column(Modifier.padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.secondary, fontSize = 12.sp)
            Text(valueLabel, color = colors.text, fontSize = 12.sp)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.raised,
            ),
        )
    }
}

@Composable
private fun SecondarySmallButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = Modifier
            .clip(AicoPillShape)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        color = colors.text,
        fontSize = 12.sp,
    )
}

@Composable
private fun SecondaryButtonFull(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(AicoPillShape)
            .background(colors.surface)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(label, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        modifier
            .height(48.dp)
            .clip(AicoPillShape)
            .background(if (enabled) colors.accent else colors.raised)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (enabled) Color.White else colors.secondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun EmptyConnectionCard(
    onServers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    Column(
        modifier
            .fillMaxWidth()
            .padding(AicoSpacing.screen),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("还没有连接 ComfyUI", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "在服务器页添加地址后即可使用完整工作流。",
            modifier = Modifier.padding(top = 8.dp),
            color = colors.secondary,
            fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Text(
            "打开服务器",
            modifier = Modifier
                .padding(top = 14.dp)
                .clip(AicoPillShape)
                .background(colors.accent)
                .clickable(onClick = onServers)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            color = Color.White,
            fontSize = 13.sp,
        )
    }
}

private fun kotlinx.serialization.json.JsonElement.primitiveText(): String =
    (this as? kotlinx.serialization.json.JsonPrimitive)
        ?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.contentOrNull.orEmpty()

private fun primitiveFor(kind: FieldKind, text: String): kotlinx.serialization.json.JsonElement = when (kind) {
    FieldKind.INT -> kotlinx.serialization.json.JsonPrimitive(text.toIntOrNull())
    FieldKind.FLOAT -> kotlinx.serialization.json.JsonPrimitive(text.toDoubleOrNull())
    FieldKind.BOOLEAN -> kotlinx.serialization.json.JsonPrimitive(text.toBooleanStrictOrNull())
    else -> kotlinx.serialization.json.JsonPrimitive(text)
}
