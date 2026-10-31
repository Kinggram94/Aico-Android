package com.aico.mobile.ui.comfyui

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.aico.mobile.data.comfyui.ComfyResult
import com.aico.mobile.ui.components.AicoViewerAction
import com.aico.mobile.ui.components.AicoViewerActionRail
import com.aico.mobile.ui.components.LightSystemBarIcons
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.util.saveFileToGallery
import com.aico.mobile.util.shareFile
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Full-screen liquid-glass artwork viewer: swipe between results, four glass actions. */
@Composable
fun ComfyResultViewer(
    results: List<ComfyResult>,
    startIndex: Int,
    onDismiss: () -> Unit,
    onUseAsReference: ((ComfyResult) -> Unit)? = null,
    onDelete: ((ComfyResult) -> Unit)? = null,
) {
    if (results.isEmpty()) return
    LightSystemBarIcons()
    val pager = rememberPagerState(
        initialPage = startIndex.coerceIn(0, results.lastIndex),
    ) { results.size }
    val index = pager.currentPage.coerceIn(0, results.lastIndex)
    val current = results[index]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val title = remember(current.filename) {
        current.filename.substringBeforeLast('.').ifBlank { current.filename }
    }
    val date = remember(current.localPath) {
        current.localPath.takeIf { it.isNotBlank() }
            ?.let { SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(File(it).lastModified())) }
            .orEmpty()
    }
    val meta = listOfNotNull(
        "ComfyUI",
        current.mime.substringAfter('/', "").uppercase().takeIf { it.isNotBlank() },
        current.subfolder.takeIf { it.isNotBlank() },
        date.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    fun saveCurrent() {
        if (saving || current.localPath.isBlank()) return
        scope.launch {
            saving = true
            runCatching { saveFileToGallery(context, File(current.localPath), current.mime) }
                .onSuccess {
                    Toast.makeText(context, "已保存到相册", Toast.LENGTH_SHORT).show()
                }
                .onFailure { failure ->
                    Toast.makeText(
                        context,
                        failure.comfyMessage("保存失败"),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            saving = false
        }
    }

    fun shareCurrent() {
        if (sharing || current.localPath.isBlank()) return
        scope.launch {
            sharing = true
            runCatching { shareFile(context, File(current.localPath), current.mime) }
                .onSuccess { intent ->
                    context.startActivity(Intent.createChooser(intent, "分享图片"))
                }
                .onFailure { failure ->
                    Toast.makeText(
                        context,
                        failure.comfyMessage("分享失败"),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            sharing = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                val item = results[page]
                if (item.localPath.isNotBlank()) {
                    AsyncImage(
                        model = File(item.localPath),
                        contentDescription = item.filename,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "结果文件尚未下载",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            Text(
                "${index + 1} / ${results.size}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.34f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )

            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.4f to Color.Black.copy(alpha = 0.70f),
                            1f to Color.Black,
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    meta,
                    color = Color.White.copy(alpha = 0.58f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                AicoViewerActionRail(
                    actions = listOf(
                        AicoViewerAction(
                            icon = Icons.Outlined.Close,
                            label = "关闭",
                            onClick = onDismiss,
                        ),
                        AicoViewerAction(
                            icon = Icons.Outlined.Download,
                            label = "保存",
                            contentDescription = "保存到相册",
                            enabled = !saving && current.localPath.isNotBlank(),
                            loading = saving,
                            onClick = { saveCurrent() },
                        ),
                        AicoViewerAction(
                            icon = Icons.Outlined.Share,
                            label = "分享",
                            enabled = !sharing && current.localPath.isNotBlank(),
                            loading = sharing,
                            onClick = { shareCurrent() },
                        ),
                        AicoViewerAction(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "删除",
                            enabled = onDelete != null && current.localPath.isNotBlank(),
                            danger = true,
                            onClick = { confirmDelete = true },
                        ),
                    ),
                )
            }

            if (confirmDelete) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier
                            .padding(horizontal = 28.dp)
                            .fillMaxWidth()
                            .glassCard(RoundedCornerShape(24.dp))
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Text(
                            "删除这张图片？",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "只删除手机本地文件，不影响 ComfyUI 电脑上的结果。",
                            color = Color.White.copy(alpha = 0.62f),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = { confirmDelete = false }) {
                                Text("取消", color = Color.White.copy(alpha = 0.7f))
                            }
                            TextButton(onClick = {
                                confirmDelete = false
                                onDelete?.invoke(current)
                            }) {
                                Text("删除", color = Color(0xFFFF6B6B))
                            }
                        }
                    }
                }
            }
        }
    }
}

