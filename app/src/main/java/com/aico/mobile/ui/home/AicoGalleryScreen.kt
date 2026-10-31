package com.aico.mobile.ui.home

import android.content.Context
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.aico.mobile.ActiveSession
import com.aico.mobile.AppGraph
import com.aico.mobile.data.dto.Attachment
import com.aico.mobile.data.dto.attachments
import com.aico.mobile.ui.comfy.ResultViewer
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoScreenBackground
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoRadiusImage
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private data class AicoGalleryImage(
    val attachment: Attachment,
    val conversationTitle: String,
    val timestamp: Long,
)

/** One grid entry across every conversation; thumbnails are served by the desktop. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AicoGalleryScreen(
    graph: AppGraph,
    onBack: () -> Unit,
) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<AicoGalleryImage>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }
    var viewer by remember { mutableStateOf<Pair<List<Attachment>, Int>?>(null) }
    val galleryPrefs = remember(context) {
        context.getSharedPreferences("aico_ui", Context.MODE_PRIVATE)
    }
    var hiddenIds by remember {
        mutableStateOf(galleryPrefs.getStringSet("hiddenGalleryIds", emptySet()).orEmpty())
    }
    BackHandler(onBack = onBack)

    LaunchedEffect(reload, session.connection.id, hiddenIds) {
        if (!refreshing) items = null
        error = null
        try {
            items = loadAicoGallery(session).filterNot { it.attachment.id in hiddenIds }
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            error = exception.message ?: "读取图片失败"
        } finally {
            refreshing = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        AicoScreenBackground()
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "全部图片",
                            color = AicoText,
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        Text(
                            "所有会话中生成的图片",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                PullToRefreshBox(
                    isRefreshing = refreshing,
                    onRefresh = {
                        refreshing = true
                        reload += 1
                    },
                    modifier = Modifier.weight(1f),
                ) {
                when {
                    error != null -> GalleryMessage(
                        title = "读取失败",
                        message = error.orEmpty(),
                        action = "重试",
                        onAction = { reload += 1 },
                    )
                    items == null -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = AicoText, strokeWidth = 2.dp)
                    }
                    items.orEmpty().isEmpty() -> GalleryMessage(
                        title = "还没有图片",
                        message = "在任意会话里让 Aico 生成图片后，会汇总到这里。",
                        action = "刷新",
                        onAction = { reload += 1 },
                    )
                    else -> {
                        val images = items.orEmpty()
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 6.dp,
                                bottom = 24.dp,
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            itemsIndexed(images, key = { _, item -> item.attachment.id }) { index, item ->
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(AicoRadiusImage))
                                        .clickable {
                                            viewer = images.map { it.attachment } to index
                                        },
                                ) {
                                    AsyncImage(
                                        model = galleryRequest(context, session, item.attachment),
                                        contentDescription = item.attachment.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewer?.let { (attachments, index) ->
        ResultViewer(
            attachments = attachments,
            startIndex = index,
            client = session.client,
            useThumbnails = session.supportsThumbnails,
            onDismiss = { viewer = null },
            onDelete = { attachment ->
                val next = hiddenIds + attachment.id
                hiddenIds = next
                galleryPrefs.edit().putStringSet("hiddenGalleryIds", next).apply()
                viewer = null
                Toast.makeText(context, "已从图库移除", Toast.LENGTH_SHORT).show()
            },
        )
    }
}

@Composable
private fun GalleryMessage(
    title: String,
    message: String,
    action: String,
    onAction: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(20.dp))
                .padding(1.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.Icon(
                Icons.Outlined.PhotoLibrary,
                contentDescription = null,
                tint = AicoMuted,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            title,
            color = AicoText,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            message,
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            action,
            color = AicoText,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .padding(top = 14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(AicoGlassCardTint)
                .border(1.dp, AicoGlassBorder, RoundedCornerShape(999.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private suspend fun loadAicoGallery(session: ActiveSession): List<AicoGalleryImage> {
    val conversations = session.client.conversations()
    val merged = LinkedHashMap<String, AicoGalleryImage>()
    conversations.chunked(4).forEach { chunk ->
        val batch = coroutineScope {
            chunk.map { conversation ->
                async(Dispatchers.IO) {
                    runCatching {
                        session.client.messages(conversation.id).flatMap { message ->
                            if (message.role.equals("user", ignoreCase = true)) {
                                return@flatMap emptyList()
                            }
                            message.attachments()
                                .filter {
                                    it.kind == "image" || it.mime.startsWith("image/")
                                }
                                .map { attachment ->
                                    AicoGalleryImage(
                                        attachment = attachment,
                                        conversationTitle = conversation.title.ifBlank { "新对话" },
                                        timestamp = maxOf(attachment.createdAt, message.createdAt),
                                    )
                                }
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll()
        }
        batch.flatten().forEach { image ->
            val existing = merged[image.attachment.id]
            if (existing == null || image.timestamp > existing.timestamp) {
                merged[image.attachment.id] = image
            }
        }
    }
    return merged.values.sortedByDescending { it.timestamp }
}

private fun galleryRequest(
    context: Context,
    session: ActiveSession,
    attachment: Attachment,
): ImageRequest {
    val url = if (session.supportsThumbnails) {
        session.client.attachmentThumbUrl(attachment.id)
    } else {
        session.client.attachmentUrl(attachment.id)
    }
    return ImageRequest.Builder(context)
        .data(url)
        .httpHeaders(
            NetworkHeaders.Builder()
                .set("Authorization", "Bearer ${session.client.session}")
                .build(),
        )
        .build()
}