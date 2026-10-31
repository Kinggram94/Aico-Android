package com.aico.mobile.ui.redesign.comfy

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.aico.mobile.ui.redesign.AicoMediaViewerOverlay
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.PreviewData
import com.aico.mobile.ui.redesign.PreviewGalleryItem
import com.aico.mobile.ui.redesign.PreviewJob
import com.aico.mobile.ui.redesign.PreviewPrompt
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.PreviewArtwork
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.kyant.backdrop.Backdrop

@Composable
fun ComfyQueueScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var selectedTab by rememberSaveable { mutableStateOf("活动") }
    var paused by rememberSaveable { mutableStateOf(false) }
    val jobs = if (selectedTab == "活动") PreviewData.jobs else completedJobs

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = "任务队列",
            backdrop = backdrop,
            onMenu = onMenu,
            actionIcon = Icons.Outlined.MoreHoriz,
            actionDescription = "队列选项",
            onAction = { onNotice("服务器队列详情将在阶段 4 接入") },
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = AicoSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            listOf("活动 · 4", "已完成", "服务器队列").forEach { label ->
                QueueTab(
                    label = label,
                    selected = selectedTab in label,
                    onClick = {
                        selectedTab = when {
                            label.startsWith("活动") -> "活动"
                            label == "已完成" -> "已完成"
                            else -> "服务器队列"
                        }
                    },
                )
            }
        }
        SectionDivider()
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding(),
        ) {
            items(jobs, key = { it.id }) { job ->
                QueueJobRow(job, paused, onNotice)
            }
            item {
                Text(
                    if (selectedTab == "服务器队列") {
                        "更多服务器队列信息将在阶段 4 接入"
                    } else {
                        "ComfyUI · 4090\nWebSocket 已连接 · 断线自动对账"
                    },
                    modifier = Modifier.padding(AicoSpacing.screen),
                    color = if (selectedTab == "服务器队列") colors.secondary else colors.text,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                )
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
                    .clickable { paused = !paused },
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
    }
}

private val completedJobs = listOf(
    PreviewJob("done1", "暖光工作台", "已完成 · 24 秒", 1f, com.aico.mobile.ui.redesign.PreviewArt.Studio, done = true),
    PreviewJob("done2", "雾山晨光", "已完成 · 31 秒", 1f, com.aico.mobile.ui.redesign.PreviewArt.Mountains, done = true),
    PreviewJob("done3", "产品静物", "已完成 · 18 秒", 1f, com.aico.mobile.ui.redesign.PreviewArt.Bottle, done = true),
)

@Composable
private fun QueueJobRow(
    job: PreviewJob,
    paused: Boolean,
    onNotice: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AicoSpacing.screen, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        PreviewArtwork(
            job.art,
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth()) {
                Text(
                    job.title,
                    modifier = Modifier.weight(1f),
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (job.done) "完成" else "${(job.progress * 100).toInt()}%",
                    color = if (job.done) colors.success else colors.secondary,
                    fontSize = 12.sp,
                )
            }
            Text(
                if (paused && !job.done) "本地队列已暂停" else job.status,
                color = colors.secondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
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
                        .fillMaxWidth(job.progress)
                        .height(3.dp)
                        .background(if (job.done) colors.success else colors.accent),
                )
            }
        }
        Box(
            Modifier
                .size(36.dp)
                .clickable {
                    onNotice(if (job.done) "结果操作将在阶段 4 接入" else "取消任务将在阶段 4 接入")
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (job.done) Icons.Outlined.Close else Icons.Outlined.Pause,
                contentDescription = if (job.done) "移除记录" else "取消任务",
                tint = colors.secondary,
                modifier = Modifier.size(17.dp),
            )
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
fun ComfyGalleryScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var filter by rememberSaveable { mutableStateOf("全部") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val items = when (filter) {
        "图片" -> PreviewData.gallery.filter { !it.video }
        "视频" -> PreviewData.gallery.filter { it.video }
        "收藏" -> PreviewData.gallery.filter { it.favorite }
        else -> PreviewData.gallery
    }
    val selected = items.firstOrNull { it.id == selectedId }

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
                onAction = { onNotice("作品搜索将在阶段 4 接入") },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                listOf("全部", "图片", "视频", "收藏").forEach { label ->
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
                items(items, key = { it.id }) { item ->
                    GalleryCell(item) { selectedId = item.id }
                }
            }
        }
        selected?.let { item ->
            BackHandler { selectedId = null }
            AicoMediaViewerOverlay(
                item = item,
                onClose = { selectedId = null },
                onNotice = onNotice,
            )
        }
    }
}

@Composable
private fun GalleryCell(
    item: PreviewGalleryItem,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
    ) {
        PreviewArtwork(item.art, Modifier.fillMaxSize())
        if (item.video) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .background(Color.Black.copy(alpha = 0.62f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.PlayArrow,
                    "视频",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        if (item.favorite) {
            Icon(
                Icons.Outlined.FavoriteBorder,
                "已收藏",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .size(15.dp),
            )
        }
    }
}

@Composable
fun ComfyPromptLibraryScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("全部") }
    val prompts = PreviewData.prompts.filter {
        (query.isBlank() || it.title.contains(query, ignoreCase = true) ||
            it.body.contains(query, ignoreCase = true)) &&
            (category == "全部" || it.category == category)
    }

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
                onAction = { onNotice("导入与导出将在阶段 4 接入") },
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
                Box(Modifier.weight(1f).padding(start = 9.dp)) {
                    if (query.isEmpty()) {
                        Text("搜索提示词", color = colors.secondary, fontSize = 14.sp)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                        cursorBrush = SolidColor(colors.accent),
                        singleLine = true,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("全部", "场景", "人像", "产品").forEach { label ->
                    LibraryChip(label, category == label) { category = label }
                }
            }
            LazyColumn(
                Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                items(prompts, key = { it.id }) { prompt ->
                    PromptRow(prompt) { onNotice("插入提示词将在阶段 3 接入") }
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(18.dp)
                .size(52.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .clickable { onNotice("新建提示词将在阶段 4 接入") },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, "新建提示词", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun LibraryChip(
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
private fun PromptRow(
    prompt: PreviewPrompt,
    onInsert: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onInsert)
            .padding(horizontal = AicoSpacing.screen, vertical = 13.dp),
    ) {
        Text(
            prompt.title,
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            prompt.body,
            modifier = Modifier.padding(top = 5.dp),
            color = colors.secondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${prompt.category} · 使用 ${prompt.uses} 次",
                color = colors.secondary,
                fontSize = 11.sp,
            )
            Text("插入", color = colors.secondary, fontSize = 11.sp)
        }
    }
    SectionDivider(Modifier.padding(horizontal = AicoSpacing.screen))
}
