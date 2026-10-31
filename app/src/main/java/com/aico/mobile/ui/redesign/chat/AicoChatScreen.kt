package com.aico.mobile.ui.redesign.chat

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoBubbleShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.PreviewMessage
import com.aico.mobile.ui.redesign.components.AicoComposer
import com.aico.mobile.ui.redesign.components.MessageTopBar
import com.aico.mobile.ui.redesign.components.PreviewArtwork
import com.kyant.backdrop.Backdrop

@Composable
fun AicoChatScreen(
    backdrop: Backdrop?,
    messages: List<PreviewMessage>,
    draft: String,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var moreExpanded by remember { mutableStateOf(false) }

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
                    text = { Text("重命名会话") },
                    onClick = {
                        moreExpanded = false
                        onNotice("会话管理将在阶段 2 接入")
                    },
                )
                DropdownMenuItem(
                    text = { Text("分享会话") },
                    onClick = {
                        moreExpanded = false
                        onNotice("分享将在阶段 2 接入")
                    },
                )
            }
        }

        if (messages.isEmpty()) {
            ChatHome(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        } else {
            Conversation(
                messages = messages,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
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
        )
    }
}

@Composable
private fun ChatHome(modifier: Modifier = Modifier) {
    val colors = LocalAicoColors.current
    Column(
        modifier,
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
            "从一个想法开始",
            color = colors.secondary,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun Conversation(
    messages: List<PreviewMessage>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = AicoSpacing.screen,
            end = AicoSpacing.screen,
            top = 18.dp,
            bottom = 22.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        items(messages, key = { it.id }) { message ->
            if (message.fromUser) {
                UserMessage(message)
            } else {
                AssistantMessage(message)
            }
        }
    }
}

@Composable
private fun UserMessage(message: PreviewMessage) {
    val colors = LocalAicoColors.current
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Text(
            message.text,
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
private fun AssistantMessage(message: PreviewMessage) {
    val colors = LocalAicoColors.current
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            message.text,
            color = colors.text,
            fontSize = 17.sp,
            lineHeight = 27.sp,
        )
        message.art?.let { art ->
            PreviewArtwork(
                art = art,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(20.dp)),
            )
        }
        ResponseActions(
            onCopy = {},
            onNotice = {},
        )
    }
}

@Composable
private fun ResponseActions(
    onCopy: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ResponseAction(Icons.Outlined.ContentCopy, "复制回复", onCopy)
        ResponseAction(Icons.Outlined.ThumbUp, "有帮助", { onNotice("反馈将在阶段 2 接入") })
        ResponseAction(Icons.Outlined.ThumbDown, "没帮助", { onNotice("反馈将在阶段 2 接入") })
        ResponseAction(Icons.Outlined.Share, "分享", { onNotice("分享将在阶段 2 接入") })
        ResponseAction(Icons.Outlined.MoreHoriz, "更多操作", { onNotice("更多操作将在阶段 2 接入") })
    }
}

@Composable
private fun ResponseAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = LocalAicoColors.current.secondary,
            modifier = Modifier.size(17.dp),
        )
    }
}
