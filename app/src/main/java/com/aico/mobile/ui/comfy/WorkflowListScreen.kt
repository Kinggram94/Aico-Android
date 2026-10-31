package com.aico.mobile.ui.comfy

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.LinkState
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.dto.ComfyState
import com.aico.mobile.data.dto.WorkflowInfo
import com.aico.mobile.ui.components.StatusPill
import com.aico.mobile.ui.theme.AicoBlack
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.util.ErrorMessages
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private sealed interface ListState {
    data object Loading : ListState
    data class Error(val message: String) : ListState
    data class Ready(val comfy: ComfyState, val workflows: List<WorkflowInfo>) : ListState
}

@Composable
fun WorkflowListScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    onSelectWorkflow: (WorkflowInfo) -> Unit,
) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<ListState>(ListState.Loading) }
    var query by rememberSaveable { mutableStateOf("") }

    suspend fun load() {
        state = try {
            val response = session.client.workflows()
            graph.markOnline()
            ListState.Ready(response.comfy, response.workflows)
        } catch (error: UnauthorizedException) {
            graph.markExpired()
            ListState.Error(ErrorMessages.EXPIRED)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            ListState.Error(ErrorMessages.messageFor(error))
        }
    }

    LaunchedEffect(session.connection.id, session.supportsComfy) {
        if (!session.supportsComfy) {
            state = ListState.Error("电脑端 Aico 版本过旧，请升级到 1.3.0 后使用生成功能")
        } else {
            load()
        }
    }

    // A network change is the cheapest moment to recover from a load error.
    LaunchedEffect(session.connection.id) {
        graph.networkEvents.collect {
            if (graph.linkState.value != LinkState.Expired &&
                state is ListState.Error &&
                session.supportsComfy
            ) {
                load()
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AicoBlack)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回", tint = AicoText)
            }
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                Text("生成", color = AicoText, style = MaterialTheme.typography.headlineSmall)
                Text(session.connection.name, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { if (session.supportsComfy) scope.launch { load() } }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "刷新", tint = AicoText)
            }
        }

        when (val current = state) {
            ListState.Loading -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text("正在读取工作流…", color = AicoMuted, modifier = Modifier.padding(top = 12.dp))
            }
            is ListState.Error -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(current.message, color = AicoDanger)
                if (session.supportsComfy) {
                    TextButton(onClick = { scope.launch { load() } }) { Text("重试") }
                }
            }
            is ListState.Ready -> {
                ComfyStatus(current.comfy)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    placeholder = { Text("搜索工作流、模型或文件夹") },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
                val filtered = current.workflows.filter {
                    query.isBlank() ||
                        it.name.contains(query, true) ||
                        it.folder.contains(query, true) ||
                        it.models.any { model -> model.contains(query, true) }
                }
                if (filtered.isEmpty()) {
                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("没有匹配的工作流", color = AicoMuted)
                        Text(
                            "请先在电脑端 ComfyUI 的 workflows 目录准备工作流",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        filtered.groupBy { it.folder.ifBlank { "未分类" } }.forEach { (folder, items) ->
                            item(key = "folder-$folder") {
                                Text(
                                    folder,
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                                )
                            }
                            items(items, key = { it.filename }) { workflow ->
                                WorkflowCard(workflow) { onSelectWorkflow(workflow) }
                            }
                        }
                        item { Column(Modifier.padding(bottom = 24.dp)) {} }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComfyStatus(comfy: ComfyState) {
    val (label, color) = when (comfy.state) {
        "running", "external" -> "ComfyUI 运行中" to AicoSuccess
        "starting", "stopping" -> "ComfyUI 启动中" to AicoWarning
        "error" -> "ComfyUI 异常" to AicoDanger
        else -> "ComfyUI 未启动" to AicoMuted
    }
    Row(Modifier.padding(horizontal = 20.dp, vertical = 4.dp)) {
        StatusPill(label, color)
        if (comfy.detail.isNotBlank() && comfy.state == "error") {
            Text(
                comfy.detail,
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun WorkflowCard(workflow: WorkflowInfo, onClick: () -> Unit) {
    val enabled = workflow.runnable
    Column(
        Modifier
            .fillMaxWidth()
            .background(AicoCard.copy(alpha = if (enabled) 1f else 0.5f), RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(workflow.name, color = AicoText, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (workflow.requiresMedia) StatusPill("需素材", AicoWarning)
            if (workflow.supportsResolution) StatusPill("可调分辨率", AicoSuccess)
            if (workflow.promptMode == "structured") StatusPill("结构化提示词", AicoMuted)
            if (workflow.kind == "video") StatusPill("视频", AicoMuted)
        }
        if (workflow.models.isNotEmpty()) {
            Text(
                workflow.models.take(2).joinToString(" · "),
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!enabled) {
            Text(
                workflow.runNote ?: "当前不可运行",
                color = AicoDanger,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
