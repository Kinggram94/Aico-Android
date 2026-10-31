package com.aico.mobile.ui.redesign.comfy

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoFieldShape
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.aico.mobile.util.saveFileToGallery
import com.aico.mobile.util.shareFile
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ComfyQueueRealScreen(
    backdrop: Backdrop?,
    jobs: List<com.aico.mobile.data.comfyui.ComfyJob>,
    activeJobs: List<com.aico.mobile.data.comfyui.ComfyJob>,
    progressByPrompt: Map<String, com.aico.mobile.data.comfyui.ComfyProgress>,
    paused: Boolean,
    notice: String?,
    onMenu: () -> Unit,
    onCancelJob: (String) -> Unit,
    onTogglePause: () -> Unit,
    onClearServerQueue: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var tab by rememberSaveable { mutableStateOf("活动") }
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val visible = when (tab) {
        "已完成" -> jobs.filter { !it.status.isActive }
        else -> jobs
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Box {
            PageTopBar(
                title = "任务队列",
                backdrop = backdrop,
                onMenu = onMenu,
                actionIcon = Icons.Outlined.MoreHoriz,
                actionDescription = "队列选项",
                onAction = { menuExpanded = true },
            )
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(
                    text = { Text("打开作品") },
                    onClick = {
                        menuExpanded = false
                        onOpenGallery()
                    },
                )
                DropdownMenuItem(
                    text = { Text("清空服务器队列") },
                    onClick = {
                        menuExpanded = false
                        confirmClear = true
                    },
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = AicoSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            listOf("活动 · ${jobs.count { it.status.isActive }}", "全部").forEach { label ->
                QueueTab(label, when {
                    label.startsWith("活动") -> tab == "活动"
                    else -> tab == "全部"
                }) {
                    tab = if (label.startsWith("活动")) "活动" else "全部"
                }
            }
        }
        SectionDivider()
        LazyColumn(
            Modifier
                .weight(1f)
                .navigationBarsPadding(),
        ) {
            items(visible, key = { it.id }) { job ->
                QueueJobRow(
                    job = job,
                    active = activeJobs.any { it.id == job.id },
                    progress = progressByPrompt[job.promptId],
                    onCancel = { onCancelJob(job.id) },
                )
            }
            if (visible.isEmpty()) {
                item {
                    Text(
                        if (paused) "本地队列已暂停，恢复后继续提交任务。" else "当前没有 ComfyUI 任务。提交工作流后会在这里显示排队、执行和下载状态。",
                        modifier = Modifier.padding(AicoSpacing.screen),
                        color = colors.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
            }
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
                    .background(colors.surface)
                    .clickable(onClick = onTogglePause),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    if (paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    null,
                    tint = colors.text,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(20.dp),
                )
                Text(
                    if (paused) "恢复本地队列" else "暂停本地队列",
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        notice?.let {
            Text(
                it,
                modifier = Modifier.padding(horizontal = AicoSpacing.screen),
                color = colors.secondary,
                fontSize = 12.sp,
            )
        }
    }

    if (confirmClear) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空服务器队列？") },
            text = { Text("这会删除 ComfyUI 服务器上所有待执行任务，可能影响其他客户端。正在执行的任务不会被中断。") },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        confirmClear = false
                        onClearServerQueue()
                    },
                ) { Text("清空") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmClear = false }) {
                    Text("取消")
                }
            },
        )
    }
}

@Composable
private fun QueueJobRow(
    job: com.aico.mobile.data.comfyui.ComfyJob,
    active: Boolean,
    progress: com.aico.mobile.data.comfyui.ComfyProgress?,
    onCancel: () -> Unit,
) {
    val colors = LocalAicoColors.current
    val statusText = when (job.status) {
        com.aico.mobile.data.comfyui.ComfyJobStatus.LocalQueued -> "本地排队"
        com.aico.mobile.data.comfyui.ComfyJobStatus.Queued -> "排队中"
        com.aico.mobile.data.comfyui.ComfyJobStatus.Running -> {
            val p = progress
            if (active && p != null && p.max > 0) "采样中 · ${p.value} / ${p.max}" else "执行中"
        }
        com.aico.mobile.data.comfyui.ComfyJobStatus.Done -> "完成 · ${job.results.size} 个结果"
        com.aico.mobile.data.comfyui.ComfyJobStatus.Error -> job.error ?: "失败"
        com.aico.mobile.data.comfyui.ComfyJobStatus.Cancelled -> "已取消"
    }
    val value: Float = if (active && job.status == com.aico.mobile.data.comfyui.ComfyJobStatus.Running) {
        progress?.let { if (it.max > 0) it.value.toFloat() / it.max else 0f } ?: 0f
    } else {
        when (job.status) {
            com.aico.mobile.data.comfyui.ComfyJobStatus.Done -> 1f
            com.aico.mobile.data.comfyui.ComfyJobStatus.Error -> 1f
            com.aico.mobile.data.comfyui.ComfyJobStatus.Cancelled -> 1f
            else -> 0f
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AicoSpacing.screen, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text("C", color = colors.secondary, fontSize = 16.sp)
        }
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    job.workflowName,
                    modifier = Modifier.weight(1f),
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when (job.status) {
                        com.aico.mobile.data.comfyui.ComfyJobStatus.Done -> "完成"
                        com.aico.mobile.data.comfyui.ComfyJobStatus.Error -> "失败"
                        com.aico.mobile.data.comfyui.ComfyJobStatus.Cancelled -> "取消"
                        else -> "${(value * 100).toInt()}%"
                    },
                    color = when (job.status) {
                        com.aico.mobile.data.comfyui.ComfyJobStatus.Done -> colors.success
                        com.aico.mobile.data.comfyui.ComfyJobStatus.Error -> Color(0xFFFF6B63)
                        else -> colors.secondary
                    },
                    fontSize = 12.sp,
                )
            }
            Text(statusText, modifier = Modifier.padding(top = 4.dp), color = colors.secondary, fontSize = 11.sp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(colors.raised),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(
                            when (job.status) {
                                com.aico.mobile.data.comfyui.ComfyJobStatus.Done -> colors.success
                                com.aico.mobile.data.comfyui.ComfyJobStatus.Error -> Color(0xFFFF6B63)
                                else -> colors.accent
                            },
                        ),
                )
            }
        }
        if (job.status.isActive) {
            Box(
                Modifier
                    .size(36.dp)
                    .clickable(onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Pause,
                    contentDescription = "取消任务",
                    tint = colors.secondary,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
    SectionDivider(Modifier.padding(horizontal = AicoSpacing.screen))
}

@Composable
private fun QueueTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Column(
        Modifier
            .height(42.dp)
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            label,
            color = if (selected) colors.text else colors.secondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) colors.accent else Color.Transparent),
        )
    }
}

@Composable
fun ComfyGalleryRealScreen(
    backdrop: Backdrop?,
    jobs: List<com.aico.mobile.data.comfyui.ComfyJob>,
    notice: String?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf("全部") }
    var selectedPath by rememberSaveable { mutableStateOf<String?>(null) }
    val allResults = jobs.flatMap { job -> job.results.map { job to it } }
    val visible = when (filter) {
        "图片" -> allResults.filter { it.second.mime.startsWith("image/") }
        "视频" -> allResults.filter { it.second.mime.startsWith("video/") }
        else -> allResults
    }
    val selected = visible.firstOrNull { it.second.localPath == selectedPath }

    Box(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            PageTopBar(
                title = "作品",
                backdrop = backdrop,
                onMenu = onMenu,
                actionIcon = Icons.Outlined.Search,
                actionDescription = "搜索作品",
                onAction = { onNotice("作品搜索将在后续版本接入") },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                listOf("全部", "图片", "视频").forEach { label ->
                    Text(
                        label,
                        modifier = Modifier.clickable { filter = label },
                        color = if (filter == label) colors.text else colors.secondary,
                        fontSize = 12.sp,
                        fontWeight = if (filter == label) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = AicoSpacing.screen,
                    end = AicoSpacing.screen,
                    top = 4.dp,
                    bottom = 18.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(visible, key = { it.second.localPath }) { pair ->
                    ResultCell(pair.second) { selectedPath = pair.second.localPath }
                }
            }
            if (visible.isEmpty()) {
                Text(
                    "还没有本地作品。生成完成后会自动下载到这里。",
                    modifier = Modifier.padding(AicoSpacing.screen),
                    color = colors.secondary,
                    fontSize = 13.sp,
                )
            }
        }
        selected?.let { (job, result) ->
            BackHandler { selectedPath = null }
            ResultViewer(
                result = result,
                jobName = job.workflowName,
                onClose = { selectedPath = null },
                onSave = {
                    scope.launch {
                        runCatching { saveFileToGallery(context, File(result.localPath), result.mime) }
                            .onSuccess { onNotice("已保存到相册") }
                            .onFailure { onNotice(it.message ?: "保存失败") }
                    }
                },
                onShare = {
                    scope.launch {
                        runCatching { shareFile(context, File(result.localPath), result.mime) }
                            .onSuccess { intent ->
                                context.startActivity(
                                    android.content.Intent.createChooser(intent, "分享"),
                                )
                            }
                            .onFailure { onNotice(it.message ?: "分享失败") }
                    }
                },
            )
        }
    }
}

@Composable
private fun ResultCell(
    result: com.aico.mobile.data.comfyui.ComfyResult,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
    ) {
        if (result.mime.startsWith("video/")) {
            LocalVideoThumbnail(result.localPath, Modifier.fillMaxSize())
        } else {
            LocalFileImage(result.localPath, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun ResultViewer(
    result: com.aico.mobile.data.comfyui.ComfyResult,
    jobName: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleControl(Icons.Outlined.Close, "关闭", onClose)
            Text(
                jobName,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircleControl(Icons.Outlined.Share, "分享", onShare)
                CircleControl(Icons.Outlined.Download, "保存", onSave)
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (result.mime.startsWith("video/")) {
                LocalVideoPlayer(
                    path = result.localPath,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            } else {
                LocalFileImage(result.localPath, Modifier.fillMaxWidth())
            }
        }
        Text(
            result.filename,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CircleControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(21.dp))
    }
}

@Composable
fun LocalFileImage(
    path: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var bitmap by rememberSaveable(path) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = runCatching {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                BitmapFactory.decodeFile(path)
            }
        }.getOrNull()
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier.background(colors.surface))
    }
}

@Composable
private fun LocalVideoThumbnail(
    path: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var bitmap by rememberSaveable(path) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = runCatching {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(path)
                    retriever.getFrameAtTime(0L)
                } finally {
                    retriever.release()
                }
            }
        }.getOrNull()
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier.background(colors.surface), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Outlined.PlayArrow,
                contentDescription = "视频",
                tint = colors.secondary,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun LocalVideoPlayer(
    path: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val player = remember(path) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.fromFile(File(path))))
            prepare()
            playWhenReady = true
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    AndroidView(
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = true
            }
        },
        update = { it.player = player },
        modifier = modifier,
    )
}

@Composable
fun ComfyPromptRealScreen(
    backdrop: Backdrop?,
    prompts: List<com.aico.mobile.data.comfyui.PromptEntry>,
    notice: String?,
    onMenu: () -> Unit,
    onUse: (com.aico.mobile.data.comfyui.PromptEntry) -> Unit,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var newText by rememberSaveable { mutableStateOf("") }
    val visible = prompts.filter { query.isBlank() || it.text.contains(query, ignoreCase = true) }

    Box(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            PageTopBar(
                title = "提示词库",
                backdrop = backdrop,
                onMenu = onMenu,
                actionIcon = Icons.Outlined.MoreHoriz,
                actionDescription = "提示词库选项",
                onAction = { onNotice("导入导出将在后续版本接入") },
            )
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
                BasicTextFieldInline(query, "搜索提示词", Modifier.weight(1f)) { query = it }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen)
                    .padding(top = 8.dp, bottom = 4.dp)
                    .height(42.dp)
                    .clip(AicoFieldShape)
                    .background(colors.field)
                    .padding(horizontal = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextFieldInline(newText, "添加提示词", Modifier.weight(1f)) { newText = it }
                Text(
                    "添加",
                    modifier = Modifier
                        .clickable {
                            if (newText.isNotBlank()) {
                                onAdd(newText)
                                newText = ""
                            }
                        }
                        .padding(8.dp),
                    color = colors.accent,
                    fontSize = 13.sp,
                )
            }
            LazyColumn(
                Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                items(visible, key = { it.id }) { prompt ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onUse(prompt) }
                            .padding(horizontal = AicoSpacing.screen, vertical = 13.dp),
                    ) {
                        Text(
                            prompt.text,
                            color = colors.text,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "点击插入到正向提示词",
                                color = colors.secondary,
                                fontSize = 11.sp,
                            )
                            Text(
                                "删除",
                                modifier = Modifier.clickable { onDelete(prompt.id) },
                                color = colors.secondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    SectionDivider(Modifier.padding(horizontal = AicoSpacing.screen))
                }
                if (visible.isEmpty()) {
                    item {
                        Text(
                            "提示词库为空。添加常用提示词后点击即可插入。",
                            modifier = Modifier.padding(AicoSpacing.screen),
                            color = colors.secondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }
        }
        notice?.let {
            Text(
                it,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(AicoSpacing.screen),
                color = colors.secondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun BasicTextFieldInline(
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Box(modifier) {
        if (value.isEmpty()) {
            Text(placeholder, color = colors.secondary, fontSize = 14.sp)
        }
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(color = colors.text, fontSize = 14.sp),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
            singleLine = true,
        )
    }
}
