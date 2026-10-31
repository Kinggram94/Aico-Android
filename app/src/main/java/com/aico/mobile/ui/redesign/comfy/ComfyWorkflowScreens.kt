package com.aico.mobile.ui.redesign.comfy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoFieldShape
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.PreviewArt
import com.aico.mobile.ui.redesign.PreviewData
import com.aico.mobile.ui.redesign.PreviewWorkflow
import com.aico.mobile.ui.redesign.components.AicoSwitch
import com.aico.mobile.ui.redesign.components.MutedLabel
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.PreviewArtwork
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.kyant.backdrop.Backdrop

@Composable
fun ComfyWorkflowLibraryScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onOpenWorkflow: (PreviewWorkflow) -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("全部") }
    val visible = PreviewData.workflows.filter {
        (query.isBlank() || it.title.contains(query, ignoreCase = true)) &&
            (filter == "全部" || filter == "内置")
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
            actionIcon = Icons.Outlined.MoreHoriz,
            actionDescription = "工作流选项",
            onAction = { onNotice("工作流排序将在阶段 3 接入") },
        )
        SearchField(query) { query = it }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("全部", "内置", "自定义", "收藏").forEach { label ->
                ChoiceChip(label, filter == label) { filter = label }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Text(
                "最近使用",
                modifier = Modifier.padding(
                    start = AicoSpacing.screen,
                    end = AicoSpacing.screen,
                    top = 10.dp,
                    bottom = 4.dp,
                ),
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            visible.forEach { workflow ->
                WorkflowRow(workflow) { onOpenWorkflow(workflow) }
            }
            if (visible.isEmpty()) {
                Text(
                    "没有匹配的工作流",
                    modifier = Modifier.padding(AicoSpacing.screen),
                    color = colors.secondary,
                    fontSize = 14.sp,
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AicoSpacing.screen, vertical = 10.dp),
        ) {
            PrimaryButton(
                label = "导入工作流",
                icon = Icons.Outlined.UploadFile,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNotice("API JSON 导入将在阶段 3 接入") },
            )
        }
    }
}

@Composable
fun ComfyWorkflowEditorScreen(
    backdrop: Backdrop?,
    workflow: PreviewWorkflow,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var tab by rememberSaveable { mutableStateOf("基本") }
    var prompt by rememberSaveable {
        mutableStateOf("暖光下的极简工作台，木桌、相机、笔记本，右侧保留大面积留白，自然材质，柔和阴影")
    }
    var negative by rememberSaveable { mutableStateOf("杂乱、过度锐化、文字、水印") }
    var size by rememberSaveable { mutableStateOf("1:1") }
    var steps by rememberSaveable { mutableFloatStateOf(28f) }
    var cfg by rememberSaveable { mutableFloatStateOf(6.5f) }
    var loraStrength by rememberSaveable { mutableFloatStateOf(0.65f) }
    var loraEnabled by rememberSaveable { mutableStateOf(true) }
    var frames by rememberSaveable { mutableStateOf("49") }
    var fps by rememberSaveable { mutableStateOf("24 fps") }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = workflow.title,
            backdrop = backdrop,
            onMenu = onMenu,
            actionIcon = Icons.Outlined.MoreHoriz,
            actionDescription = "工作流设置",
            onAction = { onNotice("工作流编辑将在阶段 3 接入") },
        )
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
            when (tab) {
                "基本" -> {
                    FieldLabel("正向提示词", "提示词库")
                    PromptInput(prompt) { prompt = it }
                    FieldLabel("负向提示词", "已启用", top = 15.dp)
                    PromptInput(negative, minHeight = 50.dp) { negative = it }
                    FieldLabel("画面尺寸", "1024 × 1024", top = 15.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("1:1", "4:3", "3:4", "16:9").forEach { label ->
                            ChoiceChip(label, size == label) { size = label }
                        }
                    }
                    Row(
                        Modifier.padding(top = 15.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("种子", null)
                            SelectField("随机")
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("批次", null)
                            SelectField("1 张")
                        }
                    }
                }

                "模型" -> {
                    FieldLabel("Checkpoint", "已缓存", top = 14.dp)
                    SelectField("juggernautXL_v9.safetensors")
                    Row(
                        Modifier.padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("采样器", null)
                            SelectField("dpmpp_2m")
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("调度器", null)
                            SelectField("karras")
                        }
                    }
                    ValueSlider(
                        label = "采样步数",
                        value = steps,
                        range = 1f..60f,
                        valueLabel = steps.toInt().toString(),
                        onValueChange = { steps = it },
                    )
                    ValueSlider(
                        label = "CFG Scale",
                        value = cfg,
                        range = 1f..20f,
                        valueLabel = String.format("%.1f", cfg),
                        onValueChange = { cfg = it },
                    )
                    Text(
                        "LoRA",
                        modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(59.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Soft Light Portrait", color = colors.text, fontSize = 14.sp)
                            Text(
                                "强度 0.65 · 模型强度 0.70",
                                color = colors.secondary,
                                fontSize = 12.sp,
                            )
                        }
                        AicoSwitch(
                            checked = loraEnabled,
                            onCheckedChange = { loraEnabled = it },
                        )
                    }
                    Slider(
                        value = loraStrength,
                        onValueChange = { loraStrength = it },
                        valueRange = 0f..1f,
                        enabled = loraEnabled,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.raised,
                            disabledActiveTrackColor = colors.raised,
                        ),
                    )
                    Text(
                        "+ 添加 LoRA",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNotice("LoRA 选择将在阶段 3 接入") }
                            .padding(vertical = 13.dp),
                        color = colors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                else -> {
                    FieldLabel("参考素材", "替换", top = 14.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        PreviewArtwork(PreviewArt.Studio, Modifier.fillMaxSize())
                        Text(
                            "图片 · 原图上传",
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(9.dp)
                                .clip(AicoPillShape)
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            color = Color.White,
                            fontSize = 11.sp,
                        )
                    }
                    Row(
                        Modifier.padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("帧数", null)
                            PlainInput(frames) { frames = it }
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("帧率", null)
                            PlainInput(fps) { fps = it }
                        }
                    }
                    Row(
                        Modifier.padding(top = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            FieldLabel("跳帧", null)
                            PlainInput("0") {}
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("抽帧", null)
                            PlainInput("1") {}
                        }
                    }
                    FieldLabel("输出类型", null, top = 14.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("视频", "图片序列", "文本").forEach {
                            ChoiceChip(it, it == "视频") {}
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = AicoSpacing.screen, vertical = 10.dp),
        ) {
            PrimaryButton(
                label = if (tab == "高级") "生成视频 · 约 3 分钟" else "生成 · 约 24 秒",
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNotice("真实生成将在阶段 3 接入") },
            )
        }
    }
}

@Composable
private fun WorkflowRow(
    workflow: PreviewWorkflow,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = AicoSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PreviewArtwork(
            workflow.art,
            Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f)) {
            Text(
                workflow.title,
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                workflow.subtitle,
                color = colors.secondary,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
        Icon(
            Icons.Outlined.ChevronRight,
            null,
            tint = colors.secondary,
            modifier = Modifier.size(17.dp),
        )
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
        Icon(
            Icons.Outlined.Search,
            null,
            tint = colors.secondary,
            modifier = Modifier.size(19.dp),
        )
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
            .padding(horizontal = 11.dp, vertical = 7.dp),
        color = if (selected) Color.White else colors.secondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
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
                .width(18.dp)
                .height(2.dp)
                .background(if (selected) colors.accent else Color.Transparent, CircleShape),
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
        trailing?.let {
            Text(it, color = colors.secondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun PromptInput(
    value: String,
    minHeight: androidx.compose.ui.unit.Dp = 70.dp,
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
            textStyle = TextStyle(
                color = if (minHeight < 60.dp) colors.secondary else colors.text,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            ),
            cursorBrush = SolidColor(colors.accent),
            maxLines = 6,
        )
    }
}

@Composable
private fun PlainInput(
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Box(
        Modifier
            .fillMaxWidth()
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
private fun SelectField(value: String) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(AicoFieldShape)
            .background(colors.field)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            value,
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
            value = value,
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
private fun PrimaryButton(
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        modifier
            .height(48.dp)
            .clip(AicoPillShape)
            .background(colors.accent)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let {
            Icon(
                it,
                null,
                tint = Color.White,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(19.dp),
            )
        }
        Text(
            label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
