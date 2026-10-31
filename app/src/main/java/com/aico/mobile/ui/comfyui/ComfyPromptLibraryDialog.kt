package com.aico.mobile.ui.comfyui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aico.mobile.data.comfyui.PromptEntry
import com.aico.mobile.data.comfyui.PromptLibraryStore
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoScreenBackground
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private val promptJson = Json { ignoreUnknownKeys = true; isLenient = true }
private val jsonKeyLine = Regex("^\"[^\"]{1,64}\"\\s*:\\s*.{0,600},?$")
private val jsonStructure = Regex("^[\\[\\]{},;\\s]+$")

private val PromptBrushes = listOf(
    Brush.linearGradient(listOf(Color(0xFF3B5BA5), Color(0xFF141B2B))),
    Brush.linearGradient(listOf(Color(0xFF7A3B62), Color(0xFF1C1120))),
    Brush.linearGradient(listOf(Color(0xFF2C6E5B), Color(0xFF0D1714))),
    Brush.linearGradient(listOf(Color(0xFF8A5A2B), Color(0xFF1B1410))),
    Brush.linearGradient(listOf(Color(0xFF46427F), Color(0xFF131228))),
    Brush.linearGradient(listOf(Color(0xFF2F6E74), Color(0xFF0E1A1D))),
)

/**
 * Prompt library shown as cards, opened from the generate page. Its buttons use
 * the same liquid-glass recipe as the top-right gallery button and sample a
 * local background layer: glass drawn inside the shell's own layer recursed in
 * libhwui and killed the process.
 */
@Composable
internal fun ComfyPromptLibraryDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { PromptLibraryStore(context) }
    var prompts by remember { mutableStateOf(store.list()) }
    var draftEntry by remember { mutableStateOf<PromptEntry?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<PromptEntry?>(null) }
    var importing by remember { mutableStateOf(false) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            try {
                val file = readPickedFile(context, uri)
                val text = file.bytes.toString(Charsets.UTF_8)
                if (looksLikeWorkflowJson(text)) {
                    Toast.makeText(context, "这是工作流 JSON，请到工作流库导入", Toast.LENGTH_LONG).show()
                } else {
                    val added = store.addAll(parsePromptFile(text))
                    prompts = store.list()
                    Toast.makeText(
                        context,
                        if (added > 0) "已导入 $added 条提示词" else "没有找到可导入的提示词",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                Toast.makeText(context, error.comfyMessage("读取提示词失败"), Toast.LENGTH_SHORT).show()
            } finally {
                importing = false
            }
        }
    }

    val glassBackdrop = rememberLayerBackdrop()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().layerBackdrop(glassBackdrop)) {
                AicoScreenBackground()
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = ComfyContentPadding),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 64.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AicoCircleIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "关闭词库",
                        onClick = onDismiss,
                        backdrop = glassBackdrop,
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            "词库",
                            color = AicoText,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            if (prompts.isEmpty()) "存放常用提示词，点卡片直接填入生成页"
                            else "${prompts.size} 条提示词 · 点按填入生成页",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (prompts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ComfyCard {
                                Text("词库还是空的", color = AicoText, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "点右下角的 + 写一条常用提示词，之后在生成页一键填入。",
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    } else {
                        items(prompts, key = { it.id }) { entry ->
                            PromptCard(
                                entry = entry,
                                onUse = { onPick(entry.text) },
                                onEdit = {
                                    draftEntry = entry
                                    editorOpen = true
                                },
                                onDelete = { deleteTarget = entry },
                            )
                        }
                    }
                }
            }

            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = ComfyContentPadding, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(AicoButtonTokens.ActionGap),
                verticalAlignment = Alignment.Bottom,
            ) {
                AicoCircleIconButton(
                    icon = Icons.Outlined.Download,
                    contentDescription = "导入提示词文件",
                    onClick = { importer.launch(arrayOf("text/plain", "application/json")) },
                    enabled = !importing,
                    backdrop = glassBackdrop,
                )
                AicoCircleIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "新增提示词",
                    onClick = {
                        draftEntry = null
                        editorOpen = true
                    },
                    backdrop = glassBackdrop,
                )
            }
        }
    }

    if (editorOpen) {
        val existing = draftEntry
        ComfyPromptDraftDialog(
            title = if (existing == null) "新增提示词" else "编辑提示词",
            subtitle = if (existing == null) "保存后在词库里以卡片展示。" else "修改后立即生效。",
            initial = existing?.text.orEmpty(),
            onDismiss = { editorOpen = false },
            onSave = { text ->
                if (existing == null) store.add(text) else store.update(existing.id, text)
                prompts = store.list()
                editorOpen = false
            },
        )
    }

    deleteTarget?.let { entry ->
        ComfyPromptDeleteDialog(
            text = entry.text,
            onDismiss = { deleteTarget = null },
            onDelete = {
                store.delete(entry.id)
                prompts = store.list()
                deleteTarget = null
            },
        )
    }
}

@Composable
private fun PromptCard(
    entry: PromptEntry,
    onUse: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    ComfyCard(
        onClick = onUse,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(promptBrush(entry.id)),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.MenuBook,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.weight(1f))
                Text(
                    "${entry.text.length} 字",
                    color = Color.White,
                    fontSize = 9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.34f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(AicoButtonTokens.IconSize),
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "更多操作",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = AicoGlassSheetTint,
                        tonalElevation = 0.dp,
                        shadowElevation = 16.dp,
                        border = BorderStroke(1.dp, AicoGlassBorder),
                    ) {
                        DropdownMenuItem(
                            text = { Text("编辑") },
                            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        HorizontalDivider(color = AicoBorder)
                        DropdownMenuItem(
                            text = { Text("删除", color = AicoDanger) },
                            leadingIcon = {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = AicoDanger)
                            },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }
            Text(
                entry.text,
                color = Color.White,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            )
        }
        Column(Modifier.padding(12.dp)) {
            Text(
                "点按填入生成页",
                color = AicoText,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                "添加于 ${formatComfyTime(entry.createdAt)}",
                color = AicoMuted,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

private fun promptBrush(id: String): Brush =
    PromptBrushes[(id.hashCode().ushr(1)) % PromptBrushes.size]

private fun parsePromptFile(text: String): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return emptyList()
    val root = runCatching { promptJson.parseToJsonElement(trimmed) }.getOrNull()
    if (root != null) {
        val collected = mutableListOf<String>()
        collectPromptText(root, collected)
        val cleaned = cleanPrompts(collected)
        if (cleaned.isNotEmpty()) return cleaned
    }
    return cleanPrompts(trimmed.lines())
}

private fun collectPromptText(element: JsonElement, out: MutableList<String>) {
    when (element) {
        is JsonArray -> element.forEach { collectPromptText(it, out) }
        is JsonObject -> {
            val before = out.size
            listOf("prompt", "text", "content", "positive", "value").forEach { key ->
                val value = element[key]
                if (value is JsonPrimitive && value.isString && value.content.isNotBlank()) {
                    out += value.content
                }
            }
            if (out.size == before) {
                element.values.forEach { value ->
                    if (value !is JsonPrimitive || value.isString) collectPromptText(value, out)
                }
            }
        }
        is JsonPrimitive -> if (element.isString && element.content.isNotBlank()) {
            out += element.content
        }
    }
}

private fun cleanPrompts(lines: List<String>): List<String> =
    lines.map { it.trim() }
        .filter { it.isNotEmpty() }
        .filterNot { jsonStructure.matches(it) || jsonKeyLine.matches(it) }
        .distinct()

private fun looksLikeWorkflowJson(text: String): Boolean =
    text.contains("\"class_type\"") && text.contains("\"inputs\"")
