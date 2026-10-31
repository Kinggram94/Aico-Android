package com.aico.mobile.ui.comfy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.ui.components.AicoViewerAction
import com.aico.mobile.ui.components.AicoViewerActionRail
import com.aico.mobile.ui.components.LightSystemBarIcons
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.util.saveToGallery
import com.aico.mobile.util.shareAttachment
import kotlinx.coroutines.launch

@Composable
fun ResultViewer(
    attachments: List<Attachment>,
    startIndex: Int,
    client: AicoClient,
    useThumbnails: Boolean = false,
    onDismiss: () -> Unit,
    onDelete: ((Attachment) -> Unit)? = null,
) {
    if (attachments.isEmpty()) return
    LightSystemBarIcons()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        Toast.makeText(
            context,
            if (granted) "已授予权限，请再点一次保存" else "需要存储权限才能保存",
            Toast.LENGTH_SHORT,
        ).show()
    }
    val pager = rememberPagerState(initialPage = startIndex.coerceIn(0, attachments.lastIndex)) {
        attachments.size
    }
    var confirmDelete by remember { mutableStateOf(false) }
    BackHandler(onBack = onDismiss)
    Column(
        Modifier.fillMaxSize().background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
    ) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            val item = attachments[index]
            if (item.kind == "video") {
                VideoPlayer(
                    url = client.attachmentUrl(item.id),
                    session = client.session,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                RemoteAttachmentImage(
                    client = client,
                    item = item,
                    useThumbnails = useThumbnails,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // The viewer always has a black backdrop, so the action rail needs its
        // own dark glass so icons stay visible in both themes.
        Box(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f)),
                    ),
                )
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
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
                        onClick = {
                            val item = attachments[pager.currentPage]
                            val needsPermission = Build.VERSION.SDK_INT <= 28 &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPermission) {
                                savePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            } else {
                                scope.launch {
                                    runCatching { saveToGallery(context, client, item) }
                                        .onSuccess { Toast.makeText(context, "已保存到相册", Toast.LENGTH_SHORT).show() }
                                        .onFailure { Toast.makeText(context, it.message ?: "保存失败", Toast.LENGTH_SHORT).show() }
                                }
                            }
                        },
                    ),
                    AicoViewerAction(
                        icon = Icons.Outlined.Share,
                        label = "分享",
                        onClick = {
                            val item = attachments[pager.currentPage]
                            scope.launch {
                                runCatching { shareAttachment(context, client, item) }
                                    .onSuccess { context.startActivity(Intent.createChooser(it, "分享")) }
                                    .onFailure { Toast.makeText(context, it.message ?: "分享失败", Toast.LENGTH_SHORT).show() }
                            }
                        },
                    ),
                    AicoViewerAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "删除",
                        enabled = onDelete != null,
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
                    .background(Color.Black.copy(alpha = 0.60f)),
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
                        "将从当前图库中移除这张图片。",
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
                            val item = attachments[pager.currentPage]
                            onDelete?.invoke(item)
                        }) {
                            Text("删除", color = Color(0xFFFF6B6B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoteAttachmentImage(
    client: AicoClient,
    item: Attachment,
    useThumbnails: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var fullLoaded by remember(item.id) { mutableStateOf(false) }
    val headers = remember(client.session) {
        NetworkHeaders.Builder()
            .add("Authorization", "Bearer ${client.session}")
            .build()
    }
    Box(modifier) {
        if (useThumbnails) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(client.attachmentThumbUrl(item.id))
                    .httpHeaders(headers)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(client.attachmentUrl(item.id))
                .httpHeaders(headers)
                .build(),
            contentDescription = item.name,
            onSuccess = { fullLoaded = true },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (fullLoaded || !useThumbnails) 1f else 0f },
        )
    }
}

@Composable
private fun VideoPlayer(url: String, session: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val exo = remember {
        ExoPlayer.Builder(context).build()
    }
    LaunchedEffect(url) {
        val source = ProgressiveMediaSource.Factory(
            DefaultHttpDataSource.Factory().setDefaultRequestProperties(
                mapOf("Authorization" to "Bearer $session")
            )
        ).createMediaSource(MediaItem.fromUri(url))
        exo.setMediaSource(source)
        exo.prepare()
        exo.playWhenReady = true
    }
    DisposableEffect(Unit) {
        onDispose { exo.release() }
    }
    AndroidView(
        factory = { PlayerView(it).apply { this.player = exo } },
        modifier = modifier,
    )
}
