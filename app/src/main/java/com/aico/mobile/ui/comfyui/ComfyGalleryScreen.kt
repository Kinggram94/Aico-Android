package com.aico.mobile.ui.comfyui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyImageSource
import com.aico.mobile.data.comfyui.ComfyJob
import com.aico.mobile.data.comfyui.ComfyReferenceHandoff
import com.aico.mobile.data.comfyui.ComfyResult
import com.aico.mobile.data.comfyui.mimeFor
import com.aico.mobile.ui.components.AicoCenterDialog
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.PressableBox
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGridGap
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoOverlay
import com.aico.mobile.ui.theme.AicoRadiusImage
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoThemeMode
import com.aico.mobile.ui.theme.AicoThemeState
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** One downloaded image plus the job that produced it. */
internal data class GalleryImage(
    val result: ComfyResult,
    val job: ComfyJob,
)

/** Video outputs and empty local paths are excluded from the image grid. */
internal fun galleryImages(jobs: List<ComfyJob>): List<GalleryImage> = jobs.flatMap { job ->
    job.results
        .filter { it.localPath.isNotBlank() && it.isGalleryImage() }
        .map { GalleryImage(it, job) }
}

internal fun ComfyResult.isGalleryImage(): Boolean {
    val resolved = mime.takeIf { it.startsWith("image/") } ?: mimeFor(filename)
    return resolved.startsWith("image/")
}

@Composable
fun ComfyGalleryScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    onUseAsReference: () -> Unit,
) {
    val jobs by graph.comfy.gallery.collectAsStateWithLifecycle()
    val images = remember(jobs) { galleryImages(jobs) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var readingPath by remember { mutableStateOf<String?>(null) }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var deleteConfirm by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var clearConfirm by remember { mutableStateOf(false) }
    var clearing by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val selecting = selectedPaths.isNotEmpty()

    BackHandler {
        if (selecting) selectedPaths = emptySet() else onBack()
    }

    fun toggleSelection(path: String) {
        selectedPaths = if (path in selectedPaths) selectedPaths - path else selectedPaths + path
    }

    fun deleteSelected() {
        if (deleting || selectedPaths.isEmpty()) return
        scope.launch {
            deleting = true
            graph.comfy.deleteGalleryItems(selectedPaths)
                .onSuccess {
                    selectedPaths = emptySet()
                    deleteConfirm = false
                }
                .onFailure { error ->
                    toast(context, error.comfyMessage("删除图片失败"))
                }
            deleting = false
        }
    }

    fun useAsReference(image: GalleryImage) {
        if (readingPath != null) return
        scope.launch {
            readingPath = image.result.localPath
            try {
                val bytes = withContext(Dispatchers.IO) { File(image.result.localPath).readBytes() }
                val mime = image.result.mime
                    .takeIf { it.startsWith("image/") }
                    ?: mimeFor(image.result.filename)
                ComfyReferenceHandoff.offer(
                    ComfyImageSource(bytes = bytes, mime = mime, name = image.result.filename),
                )
                toast(context, "已放入参考图，接下来直接生成")
                onUseAsReference()
            } catch (error: Exception) {
                toast(context, error.comfyMessage("读取图片失败"))
            } finally {
                readingPath = null
            }
        }
    }

    val glassBackdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(glassBackdrop)
                .background(AicoBackground),
        )
        Column(Modifier.fillMaxSize()) {
            GalleryHeader(
                backdrop = glassBackdrop,
            count = images.size,
            selectedCount = selectedPaths.size,
            allSelected = images.isNotEmpty() && selectedPaths.size == images.size,
            deleting = deleting,
            onBack = onBack,
            onCancelSelection = { selectedPaths = emptySet() },
            onToggleSelectAll = {
                selectedPaths = if (images.isNotEmpty() && selectedPaths.size == images.size) {
                    emptySet()
                } else {
                    images.map { it.result.localPath }.toSet()
                }
            },
            onDelete = { deleteConfirm = true },
            clearing = clearing,
            onClear = { clearConfirm = true },
        )
        if (images.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                ComfyEmptyState(
                    icon = Icons.Outlined.PhotoLibrary,
                    title = "还没有生成结果",
                    message = "生成结果会出现在这里",
                    primaryLabel = "返回",
                    onPrimary = onBack,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = ComfyContentPadding,
                    end = ComfyContentPadding,
                    top = 6.dp,
                    bottom = ComfyBottomSpace,
                ),
                horizontalArrangement = Arrangement.spacedBy(AicoGridGap),
                verticalArrangement = Arrangement.spacedBy(AicoGridGap),
            ) {
                itemsIndexed(
                    items = images,
                    key = { _, image -> image.result.localPath },
                ) { index, image ->
                    GalleryCard(
                        image = image,
                        reading = readingPath == image.result.localPath,
                        selectionMode = selecting,
                        selected = image.result.localPath in selectedPaths,
                        onClick = {
                            if (selecting) {
                                toggleSelection(image.result.localPath)
                            } else {
                                viewerIndex = index
                            }
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            toggleSelection(image.result.localPath)
                        },
                        onUseAsReference = { useAsReference(image) },
                    )
                }
            }
        }
        }
    }

    if (clearConfirm) {
        AicoCenterDialog(
            onDismissRequest = { if (!clearing) clearConfirm = false },
            title = "清除生成记录",
            subtitle = "删除本机任务记录和已下载图片。\n不影响 ComfyUI 电脑上的文件，无法撤销。",
            surfaceTint = if (AicoThemeState.mode == AicoThemeMode.Dark) {
                Color(0xF2292930)
            } else {
                Color(0xF7FFFFFF)
            },
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GalleryGlassAction(
                    label = "取消",
                    enabled = !clearing,
                    onClick = { clearConfirm = false },
                    modifier = Modifier.weight(1f),
                )
                GalleryGlassAction(
                    label = if (clearing) "清除中…" else "清除",
                    danger = true,
                    enabled = !clearing,
                    onClick = {
                        if (!clearing) {
                            scope.launch {
                                clearing = true
                                graph.comfy.clearGallery().fold(
                                    onSuccess = {
                                        clearConfirm = false
                                        toast(context, "已清除本地生成记录")
                                    },
                                    onFailure = {
                                        clearConfirm = false
                                        toast(context, it.comfyMessage("清除失败"))
                                    },
                                )
                                clearing = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (deleteConfirm) {
        AicoGlassDialog(
            onDismissRequest = { if (!deleting) deleteConfirm = false },
            title = { Text("删除图片", color = AicoText) },
            text = {
                Text(
                    "删除选中的 ${selectedPaths.size} 张图片？只删除手机本地文件，不影响 ComfyUI 电脑上的结果。",
                    color = AicoMuted,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { deleteSelected() },
                ) { Text(if (deleting) "删除中…" else "删除", color = AicoDanger) }
            },
            dismissButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = { deleteConfirm = false },
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }

    viewerIndex?.let { index ->
        ComfyResultViewer(
            results = images.map { it.result },
            startIndex = index,
            onDismiss = { viewerIndex = null },
            onUseAsReference = { result ->
                images.firstOrNull { it.result.localPath == result.localPath }
                    ?.let { useAsReference(it) }
            },
            onDelete = { result ->
                if (!deleting && result.localPath.isNotBlank()) {
                    scope.launch {
                        deleting = true
                        graph.comfy.deleteGalleryItems(setOf(result.localPath))
                            .onSuccess { viewerIndex = null }
                            .onFailure { error ->
                                toast(context, error.comfyMessage("删除图片失败"))
                            }
                        deleting = false
                    }
                }
            },
        )
    }
}

@Composable
private fun GalleryGlassAction(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
) {
    val shape = RoundedCornerShape(999.dp)
    val dark = AicoThemeState.mode == AicoThemeMode.Dark
    val fill = when {
        danger && dark -> AicoDanger.copy(alpha = 0.20f)
        danger -> AicoDanger.copy(alpha = 0.10f)
        dark -> Color.White.copy(alpha = 0.08f)
        else -> AicoBackground.copy(alpha = 0.95f)
    }
    val stroke = when {
        danger -> AicoDanger.copy(alpha = if (dark) 0.45f else 0.28f)
        dark -> Color.White.copy(alpha = 0.14f)
        else -> AicoGlassBorder.copy(alpha = 0.55f)
    }
    PressableBox(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        pressedScale = 0.96f,
        showOverlay = false,
        modifier = modifier
            .height(AicoButtonTokens.DialogActionHeight)
            .background(fill, shape)
            .border(1.dp, stroke, shape),
    ) {
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = if (dark) 0.05f else 0.12f), Color.Transparent),
                ),
            ),
        )
        Text(
            label,
            color = if (danger) AicoDanger else AicoText,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

@Composable
private fun GalleryHeader(
    backdrop: com.kyant.backdrop.Backdrop?,
    count: Int,
    selectedCount: Int,
    allSelected: Boolean,
    deleting: Boolean,
    onBack: () -> Unit,
    onCancelSelection: () -> Unit,
    onToggleSelectAll: () -> Unit,
    onDelete: () -> Unit,
    clearing: Boolean,
    onClear: () -> Unit,
) {
    val selecting = selectedCount > 0
    val pill = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            AicoCircleIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "取消选择",
                onClick = onCancelSelection,
                backdrop = backdrop,
            )
        }
        Column(
            Modifier.weight(1f).padding(start = if (selecting) 12.dp else 0.dp),
        ) {
            Text(
                if (selecting) "已选择 $selectedCount 张" else "画廊",
                color = AicoText,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                if (selecting) "点击图片继续选择" else "$count 张图片 · 已下载到本地",
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (selecting) {
            Text(
                if (allSelected) "取消全选" else "全选",
                color = AicoText,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(pill)
                    .background(AicoGlassCardTint)
                    .border(1.dp, AicoGlassBorder, pill)
                    .clickable(enabled = !deleting, onClick = onToggleSelectAll)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            if (deleting) {
                CircularProgressIndicator(
                    Modifier.padding(start = 10.dp).size(16.dp),
                    strokeWidth = 2.dp,
                    color = AicoDanger,
                )
            } else {
                Text(
                    "删除",
                    color = AicoDanger,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(pill)
                        .background(AicoGlassCardTint)
                        .border(1.dp, AicoGlassBorder, pill)
                        .clickable(onClick = onDelete)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        } else {
            AicoCircleIconButton(
                icon = Icons.Outlined.DeleteSweep,
                contentDescription = "清除生成记录",
                onClick = onClear,
                enabled = !clearing,
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun GalleryCard(
    image: GalleryImage,
    reading: Boolean,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUseAsReference: () -> Unit,
) {
    val shape = RoundedCornerShape(AicoRadiusImage)
    Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
        PressableBox(
            onClick = onClick,
            onLongClick = onLongClick,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (selected) {
                        Modifier.border(2.dp, AicoText, shape)
                    } else {
                        Modifier
                    },
                ),
            shape = shape,
        ) {
            AsyncImage(
                model = File(image.result.localPath),
                contentDescription = image.result.filename,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            if (selected) {
                Box(Modifier.fillMaxSize().background(AicoOverlay.copy(alpha = 0.12f)))
            }
            if (reading) {
                Box(
                    Modifier.fillMaxSize().background(AicoOverlay),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = AicoOnPrimary,
                    )
                }
            }
        }
        if (selectionMode) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) AicoText else AicoOverlay)
                    .border(1.dp, AicoOnPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "已选择",
                        tint = AicoOnPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        } else {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AicoOverlay)
                    .clickable(onClick = onUseAsReference),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.AddPhotoAlternate,
                    contentDescription = "用作参考图",
                    tint = AicoOnPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

private fun toast(context: android.content.Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}
