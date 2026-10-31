package com.aico.mobile.ui.redesign.chat

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import coil3.compose.AsyncImage
import com.aico.mobile.ActiveSession
import com.aico.mobile.data.api.RunEvent
import com.aico.mobile.data.dto.Message
import com.aico.mobile.data.dto.Skill
import com.aico.mobile.data.dto.attachments
import com.aico.mobile.util.ErrorMessages
import com.aico.mobile.util.saveToGallery
import com.aico.mobile.util.shareAttachment
import com.aico.mobile.ui.redesign.AicoBubbleShape
import com.aico.mobile.ui.redesign.AicoChatUiState
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.components.AicoComposer
import com.aico.mobile.ui.redesign.components.MessageTopBar
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch

@Composable
fun AicoRealChatScreen(
    backdrop: Backdrop?,
    session: ActiveSession?,
    chat: AicoChatUiState,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
    onPickImages: (List<android.net.Uri>) -> Unit,
    onRemoveImage: (android.net.Uri) -> Unit,
    pendingImages: List<android.net.Uri>,
    skills: List<Skill>,
    selectedSkills: List<Skill>,
    onToggleSkill: (Skill) -> Unit,
    onApprove: (String, Boolean) -> Unit,
    onCancelRun: () -> Unit,
    onDisconnect: () -> Unit,
    onRefresh: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var viewerAttachment by remember { mutableStateOf<com.aico.mobile.data.dto.Attachment?>(null) }
    var moreExpanded by remember { mutableStateOf(false) }
    var attachmentMenuExpanded by remember { mutableStateOf(false) }
    var skillMenuExpanded by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris ->
        if (uris.isNotEmpty()) onPickImages(uris)
    }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Box {
            MessageTopBar(
                backdrop = backdrop,
                onMenu = onMenu,
                onNewChat = onNewChat,
                onMore = { moreExpanded = true },
            )
            DropdownMenu(
                expanded = moreExpanded,
                onDismissRequest = { moreExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("刷新会话") },
                    onClick = {
                        moreExpanded = false
                        onRefresh()
                    },
                )
                DropdownMenuItem(
                    text = { Text("断开连接") },
                    onClick = {
                        moreExpanded = false
                        onDisconnect()
                    },
                )
            }
        }

        if (chat.messages.isEmpty() && !chat.busy) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Aico",
                    color = colors.text,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp,
                )
                Spacer(Modifier.height(9.dp))
                Text(
                    session?.connection?.name ?: "从一个想法开始",
                    color = colors.secondary,
                    fontSize = 15.sp,
                )
            }
        } else {
            RealConversation(
                chat = chat,
                session = session,
                onOpenAttachment = { viewerAttachment = it },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }

        chat.error?.let { error ->
            Text(
                error,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 6.dp),
                color = colors.text,
                fontSize = 12.sp,
                lineHeight = 18.sp,
            )
        }

        chat.approvals.values.forEach { approval ->
            ApprovalCard(
                approval = approval,
                onApprove = { onApprove(approval.id, true) },
                onDeny = { onApprove(approval.id, false) },
            )
        }

        if (pendingImages.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pendingImages.forEach { uri ->
                    Box {
                        AsyncImage(
                            model = uri,
                            contentDescription = "待发送图片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(13.dp)),
                        )
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                                .size(21.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.62f))
                                .clickable { onRemoveImage(uri) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "移除图片",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }

        AicoComposer(
            backdrop = backdrop,
            value = draft,
            onValueChange = onDraftChange,
            onSend = onSend,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .navigationBarsPadding()
                .padding(bottom = 4.dp),
            placeholder = "问问 Aico",
            onAdd = {
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            canSendOverride = draft.isNotBlank() || pendingImages.isNotEmpty(),
        )
        // The base composer renders its own send action; add the real mode tools
        // above it to keep the visual identical while exposing attachments/skills/stop.
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen)
                .navigationBarsPadding()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                ToolAction(Icons.Outlined.Tune, "选择 Skill") {
                    skillMenuExpanded = true
                }
            }
            if (chat.busy) {
                ToolAction(Icons.Outlined.Stop, "停止回复", onCancelRun)
            }
            Box {
                DropdownMenu(
                    expanded = skillMenuExpanded,
                    onDismissRequest = { skillMenuExpanded = false },
                ) {
                    if (skills.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("桌面端没有启用 Skill") },
                            onClick = { skillMenuExpanded = false },
                        )
                    }
                    skills.forEach { skill ->
                        DropdownMenuItem(
                            leadingIcon = {
                                if (skill in selectedSkills) {
                                    Icon(Icons.Outlined.Check, null, tint = colors.accent)
                                }
                            },
                            text = { Text(skill.name) },
                            onClick = { onToggleSkill(skill) },
                        )
                    }
                }
            }
        }

        viewerAttachment?.let { attachment ->
            BackHandler { viewerAttachment = null }
            AttachmentViewerOverlay(
                attachment = attachment,
                session = session,
                onClose = { viewerAttachment = null },
                onSave = {
                    scope.launch {
                        if (session == null) return@launch
                        runCatching { saveToGallery(context, session.client, attachment) }
                            .onSuccess { onNotice("已保存到相册") }
                            .onFailure { onNotice(ErrorMessages.messageFor(it)) }
                    }
                },
                onShare = {
                    scope.launch {
                        if (session == null) return@launch
                        runCatching { shareAttachment(context, session.client, attachment) }
                            .onSuccess { intent ->
                                context.startActivity(
                                    android.content.Intent.createChooser(intent, "分享"),
                                )
                            }
                            .onFailure { onNotice(ErrorMessages.messageFor(it)) }
                    }
                },
            )
        }
    }
}

@Composable
private fun RealConversation(
    chat: AicoChatUiState,
    session: ActiveSession?,
    onOpenAttachment: (com.aico.mobile.data.dto.Attachment) -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val visualItems = chat.messages.size + (if (chat.busy) 1 else 0)
    LaunchedEffect(chat.messages.size, chat.streaming, visualItems) {
        if (visualItems > 0) {
            runCatching { listState.animateScrollToItem(visualItems - 1) }
        }
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = AicoSpacing.screen,
            end = AicoSpacing.screen,
            top = 18.dp,
            bottom = 18.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        items(chat.messages, key = { it.id }) { message ->
            if (message.role == "user") {
                UserMessage(message)
            } else {
                AssistantMessage(message, session, onOpenAttachment)
            }
        }
        if (chat.busy) {
            item(key = "streaming") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (chat.reasoning.isNotBlank()) {
                        Text(
                            chat.reasoning,
                            color = LocalAicoColors.current.secondary,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                        )
                    }
                    chat.tools.forEach { tool ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .background(
                                        if (tool.finished && tool.ok) LocalAicoColors.current.success
                                        else if (tool.finished) Color(0xFFD92D20)
                                        else LocalAicoColors.current.accent,
                                        CircleShape,
                                    ),
                            )
                            Text(
                                if (tool.finished) {
                                    "${tool.label} · 完成"
                                } else {
                                    "${tool.label} · 执行中"
                                },
                                color = LocalAicoColors.current.secondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    if (chat.streaming.isNotBlank()) {
                        Text(
                            chat.streaming,
                            color = LocalAicoColors.current.text,
                            fontSize = 17.sp,
                            lineHeight = 27.sp,
                        )
                    } else if (chat.tools.isEmpty() && chat.reasoning.isBlank()) {
                        Box(
                            Modifier
                                .size(11.dp)
                                .background(LocalAicoColors.current.secondary, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessage(message: Message) {
    val colors = LocalAicoColors.current
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Text(
            message.content,
            modifier = Modifier
                .padding(start = 38.dp)
                .clip(AicoBubbleShape)
                .background(colors.userBubble)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            color = colors.userText,
            fontSize = 17.sp,
            lineHeight = 25.sp,
        )
    }
}

@Composable
private fun AssistantMessage(
    message: Message,
    session: ActiveSession?,
    onOpenAttachment: (com.aico.mobile.data.dto.Attachment) -> Unit,
) {
    val colors = LocalAicoColors.current
    val clipboard = LocalClipboardManager.current
    val attachments = message.attachments()
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (message.content.isNotBlank()) {
            Text(
                message.content,
                color = colors.text,
                fontSize = 17.sp,
                lineHeight = 27.sp,
            )
        }
        attachments.forEach { attachment ->
            if (attachment.kind == "image" && session != null) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenAttachment(attachment) },
                ) {
                    AuthImage(
                        url = session.client.attachmentThumbUrl(attachment.id),
                        token = session.client.session,
                        contentDescription = attachment.name.ifBlank { "生成图片" },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        if (message.content.isNotBlank()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable {
                            clipboard.setText(AnnotatedString(message.content))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = "复制回复",
                        tint = colors.secondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Box(
                    Modifier
                        .size(32.dp)
                        .clickable {},
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = "分享回复",
                        tint = colors.secondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthImage(
    url: String,
    token: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var bitmap by remember(url, token) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(url, token) {
        bitmap = runCatching {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val request = okhttp3.Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .build()
                okhttp3.OkHttpClient().newCall(request).execute().use { response ->
                    require(response.isSuccessful)
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }
        }.getOrNull()
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier.background(colors.surface),
        )
    }
}

@Composable
private fun AttachmentViewerOverlay(
    attachment: com.aico.mobile.data.dto.Attachment,
    session: ActiveSession?,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = LocalAicoColors.current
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
            AicoGlassCircleStatic(Icons.Outlined.Close, "关闭", onClose)
            Text(
                attachment.name.ifBlank { "生成图片" },
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AicoGlassCircleStatic(Icons.Outlined.Share, "分享", onShare)
                AicoGlassCircleStatic(Icons.Outlined.Download, "保存", onSave)
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            if (session != null) {
                AuthImage(
                    url = session.client.attachmentUrl(attachment.id),
                    token = session.client.session,
                    contentDescription = attachment.name.ifBlank { "生成图片" },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Box(Modifier.fillMaxWidth().aspectRatio(1f).background(colors.surface))
            }
        }
        Text(
            "${attachment.width ?: 0} × ${attachment.height ?: 0} · ${
                if (attachment.size > 0) "${attachment.size / 1024} KB" else ""
            }",
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun AicoGlassCircleStatic(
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
        Icon(
            icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun ApprovalCard(
    approval: RunEvent.ApprovalRequested,
    onApprove: () -> Unit,
    onDeny: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = AicoSpacing.screen, vertical = 7.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(15.dp),
    ) {
        Text(
            approval.tool.ifBlank { "需要确认" },
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            approval.detail.ifBlank { "桌面端请求执行一个工具。" },
            modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
            color = colors.secondary,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.accent)
                    .clickable(onClick = onApprove)
                    .padding(horizontal = 17.dp, vertical = 8.dp),
            ) {
                Text("允许", color = Color.White, fontSize = 12.sp)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.raised)
                    .clickable(onClick = onDeny)
                    .padding(horizontal = 17.dp, vertical = 8.dp),
            ) {
                Text("拒绝", color = colors.text, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ToolAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = LocalAicoColors.current.secondary,
            modifier = Modifier.size(19.dp),
        )
    }
}
