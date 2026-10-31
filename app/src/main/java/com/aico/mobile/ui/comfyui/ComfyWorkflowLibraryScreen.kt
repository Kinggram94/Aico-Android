package com.aico.mobile.ui.comfyui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyWorkflowSummary
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val WorkflowBrushes = listOf(
    Brush.linearGradient(listOf(Color(0xFF27466B), Color(0xFF101722))),
    Brush.linearGradient(listOf(Color(0xFF5A352B), Color(0xFF1B1210))),
    Brush.linearGradient(listOf(Color(0xFF3E2C52), Color(0xFF151019))),
    Brush.linearGradient(listOf(Color(0xFF21473B), Color(0xFF0E1713))),
    Brush.linearGradient(listOf(Color(0xFF6A4A1F), Color(0xFF1C1509))),
    Brush.linearGradient(listOf(Color(0xFF1F5160), Color(0xFF0B161B))),
)

@Composable
fun ComfyWorkflowLibraryScreen(
    graph: AppGraph,
    onOpenGenerate: () -> Unit,
    importTick: Int,
    onImportTickHandled: () -> Unit,
) {
    val workflows by graph.comfy.workflows.collectAsStateWithLifecycle()
    val selected by graph.comfy.selected.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current

    var importing by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<ComfyWorkflowSummary?>(null) }
    var renameText by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ComfyWorkflowSummary?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var tintTarget by remember { mutableStateOf<ComfyWorkflowSummary?>(null) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            try {
                val file = readPickedFile(context, uri)
                graph.comfy.importWorkflow(file.bytes, file.name).fold(
                    onSuccess = { workflow ->
                        Toast.makeText(context, "已导入并选中「${workflow.name}」", Toast.LENGTH_SHORT).show()
                    },
                    onFailure = { error ->
                        importError = workflowImportError(error.message)
                    },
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

    LaunchedEffect(importTick) {
        if (importTick <= 0) return@LaunchedEffect
        importer.launch(
            arrayOf(
                "application/json",
                "text/json",
                "text/plain",
                "application/octet-stream",
            ),
        )
        onImportTickHandled()
    }

    fun select(summary: ComfyWorkflowSummary) {
        if (selected?.id == summary.id) {
            onOpenGenerate()
            return
        }
        scope.launch {
            graph.comfy.select(summary.id).fold(
                onSuccess = { onOpenGenerate() },
                onFailure = { error ->
                    actionError = error.comfyMessage("切换工作流失败")
                },
            )
        }
    }

    val builtinCount = workflows.count { it.builtin }
    val importedCount = workflows.size - builtinCount

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = ComfyContentPadding,
                end = ComfyContentPadding,
                top = comfyTopInset(),
                bottom = 204.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ComfyPageTitle(
                    title = "工作流库",
                    subtitle = "${workflows.size} 个工作流 · 内置 $builtinCount / 导入 $importedCount",
                )
            }
            if (workflows.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    ComfyCard {
                        Text("还没有工作流", color = AicoText, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "点右下角的 + 导入 ComfyUI 导出的 API 格式 JSON。",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            } else {
                items(workflows, key = { it.id }) { summary ->
                    WorkflowCard(
                        summary = summary,
                        selected = selected?.id == summary.id,
                        onSelect = { select(summary) },
                        onRename = {
                            renameTarget = summary
                            renameText = summary.name
                        },
                        onTint = { tintTarget = summary },
                        onDelete = { deleteTarget = summary },
                    )
                }
            }
        }

    }

    importError?.let { message ->
        AicoGlassDialog(
            onDismissRequest = { importError = null },
            title = { Text("导入失败", color = AicoText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(message, color = AicoDanger)
                    Text(
                        "提示：在 ComfyUI 菜单中选择「导出（API）」；普通的界面格式 JSON 不能直接运行。",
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

    actionError?.let { message ->
        AicoGlassDialog(
            onDismissRequest = { actionError = null },
            title = { Text("操作失败", color = AicoText) },
            text = { Text(message, color = AicoMuted) },
            confirmButton = {
                TextButton(onClick = { actionError = null }) { Text("知道了") }
            },
        )
    }

    renameTarget?.let { target ->
        AicoGlassDialog(
            onDismissRequest = { if (!renaming) renameTarget = null },
            title = { Text("重命名工作流", color = AicoText) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("名称") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !renaming && renameText.isNotBlank(),
                    onClick = {
                        if (renaming) return@TextButton
                        scope.launch {
                            renaming = true
                            graph.comfy.rename(target.id, renameText).fold(
                                onSuccess = { renameTarget = null },
                                onFailure = { error ->
                                    renameTarget = null
                                    actionError = error.comfyMessage("重命名失败")
                                },
                            )
                            renaming = false
                        }
                    },
                ) { Text(if (renaming) "保存中…" else "保存") }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTarget = null },
                    enabled = !renaming,
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }

    tintTarget?.let { target ->
        AicoGlassDialog(
            onDismissRequest = { tintTarget = null },
            title = { Text("卡片颜色", color = AicoText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("选一个配色，只影响手机里的这张卡片。", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WorkflowBrushes.forEachIndexed { index, brush ->
                            val shape = CircleShape
                            Box(
                                Modifier
                                    .size(40.dp)
                                    .clip(shape)
                                    .background(brush)
                                    .border(
                                        2.dp,
                                        if (index == target.tintIndex) AicoAccent else AicoGlassBorder,
                                        shape,
                                    )
                                    .clickable {
                                        scope.launch {
                                            graph.comfy.setTint(target.id, index)
                                            tintTarget = null
                                        }
                                    },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        graph.comfy.setTint(target.id, -1)
                        tintTarget = null
                    }
                }) { Text("自动") }
            },
            dismissButton = {
                TextButton(onClick = { tintTarget = null }) { Text("取消", color = AicoMuted) }
            },
        )
    }

    deleteTarget?.let { target ->
        AicoGlassDialog(
            onDismissRequest = { if (!deleting) deleteTarget = null },
            title = { Text("删除工作流", color = AicoText) },
            text = {
                Text(
                    "删除「${target.name}」？只会移除手机里的副本，不影响 ComfyUI 电脑上的原文件。",
                    color = AicoMuted,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        if (deleting) return@TextButton
                        scope.launch {
                            deleting = true
                            graph.comfy.delete(target.id).fold(
                                onSuccess = { deleteTarget = null },
                                onFailure = { error ->
                                    deleteTarget = null
                                    actionError = error.comfyMessage("删除失败")
                                },
                            )
                            deleting = false
                        }
                    },
                ) { Text(if (deleting) "删除中…" else "删除", color = AicoDanger) }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null },
                    enabled = !deleting,
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }
}

@Composable
private fun WorkflowCard(
    summary: ComfyWorkflowSummary,
    selected: Boolean,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onTint: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    ComfyCard(
        onClick = onSelect,
        selected = selected,
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(workflowBrush(summary.id, summary.tintIndex)),
        ) {
            Icon(
                Icons.Outlined.AccountTree,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.align(Alignment.Center).size(30.dp),
            )
            Text(
                if (summary.builtin) "内置" else "导入",
                color = Color.White,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
            if (selected) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(20.dp)
                        .background(AicoAccent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "当前工作流",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                summary.name,
                color = AicoText,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "更多操作",
                        tint = AicoMuted,
                        modifier = Modifier.size(17.dp),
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
                        text = { Text("重命名") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    HorizontalDivider(color = AicoBorder)
                    DropdownMenuItem(
                        text = { Text("卡片颜色") },
                        leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onTint()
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
    }
}

private fun workflowBrush(id: String, tintIndex: Int): Brush {
    val index = if (tintIndex in WorkflowBrushes.indices) {
        tintIndex
    } else {
        (id.hashCode().ushr(1)) % WorkflowBrushes.size
    }
    return WorkflowBrushes[index]
}
