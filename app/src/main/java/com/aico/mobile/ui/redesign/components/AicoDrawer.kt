package com.aico.mobile.ui.redesign.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoCardShape
import com.aico.mobile.ui.redesign.AicoShellState
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.AppDestination
import com.aico.mobile.ui.redesign.AppSpace
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.data.dto.Conversation
import com.kyant.backdrop.Backdrop

@Composable
fun AicoDrawer(
    state: AicoShellState,
    conversations: List<Conversation>,
    backdrop: Backdrop?,
    permanent: Boolean,
    onOpenSpace: (AppSpace) -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onNewChat: () -> Unit,
    onConversation: (String) -> Unit,
    modifier: Modifier = Modifier,
    width: androidx.compose.ui.unit.Dp = AicoSpacing.drawerWidth,
) {
    val colors = LocalAicoColors.current
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = conversations.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) ||
            it.lastMessage.contains(query, ignoreCase = true)
    }
    val shape = if (permanent) RoundedCornerShape(0.dp) else RoundedCornerShape(
        topEnd = 28.dp,
        bottomEnd = 28.dp,
    )

    Column(
        modifier
            .fillMaxHeight()
            .width(width)
            .background(colors.canvas, shape)
            .padding(top = 2.dp)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (state.space == AppSpace.Aico) "Aico" else "Comfy",
                color = colors.text,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.3).sp,
            )
            Spacer(Modifier.weight(1f))
            AicoGlassCircle(
                icon = Icons.Outlined.Search,
                contentDescription = "搜索",
                onClick = { searchVisible = !searchVisible },
                backdrop = backdrop,
            )
        }

        if (searchVisible) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(colors.surface, AicoCardShape)
                    .padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.Search,
                    null,
                    tint = colors.secondary,
                    modifier = Modifier.size(18.dp),
                )
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 9.dp),
                    textStyle = TextStyle(color = colors.text, fontSize = 14.sp),
                    cursorBrush = SolidColor(colors.accent),
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            if (state.space == AppSpace.Aico) {
                Spacer(Modifier.height(10.dp))
                DrawerDestination(
                    "图片",
                    Icons.Outlined.Image,
                    state.destination == AppDestination.AicoGallery,
                ) { onNavigate(AppDestination.AicoGallery) }
                DrawerDestination(
                    "连接设备",
                    Icons.Outlined.Dns,
                    state.destination == AppDestination.Connection,
                ) { onNavigate(AppDestination.Connection) }
                DrawerDestination(
                    "Comfy 工作台",
                    Icons.Outlined.GridView,
                    false,
                    trailingChevron = true,
                ) { onOpenSpace(AppSpace.Comfy) }

                DrawerHeading("最近会话", top = 22.dp)
                filtered.forEach { conversation ->
                    Text(
                        conversation.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clickable { onConversation(conversation.id) }
                            .padding(vertical = 13.dp),
                        color = colors.text,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        "没有匹配的会话",
                        modifier = Modifier.padding(vertical = 18.dp),
                        color = colors.secondary,
                        fontSize = 14.sp,
                    )
                }
            } else {
                Spacer(Modifier.height(10.dp))
                DrawerDestination(
                    "工作流",
                    Icons.Outlined.Folder,
                    state.destination == AppDestination.ComfyWorkflows ||
                        state.destination == AppDestination.ComfyWorkflowEditor,
                ) { onNavigate(AppDestination.ComfyWorkflows) }
                DrawerDestination(
                    "任务队列",
                    Icons.Outlined.AccessTime,
                    state.destination == AppDestination.ComfyQueue,
                ) { onNavigate(AppDestination.ComfyQueue) }
                DrawerDestination(
                    "作品",
                    Icons.Outlined.Image,
                    state.destination == AppDestination.ComfyGallery,
                ) { onNavigate(AppDestination.ComfyGallery) }
                DrawerDestination(
                    "提示词库",
                    Icons.Outlined.Edit,
                    state.destination == AppDestination.PromptLibrary,
                ) { onNavigate(AppDestination.PromptLibrary) }

                DrawerHeading("当前服务器", top = 24.dp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clickable { onNavigate(AppDestination.ComfyServers) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(colors.success, RoundedCornerShape(50)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text("ComfyUI · 4090", color = colors.text, fontSize = 15.sp)
                        Text(
                            "192.168.1.26:8188 · 24 ms",
                            color = colors.secondary,
                            fontSize = 12.sp,
                        )
                    }
                    Icon(
                        Icons.Outlined.ChevronRight,
                        null,
                        tint = colors.secondary,
                        modifier = Modifier.size(17.dp),
                    )
                }

                DrawerHeading("工作空间", top = 18.dp)
                DrawerDestination(
                    "切换到 Aico 聊天",
                    Icons.Outlined.Edit,
                    false,
                    trailingChevron = true,
                ) { onOpenSpace(AppSpace.Aico) }
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AicoGlassCapsule(
                backdrop = backdrop,
                tint = colors.accent.copy(alpha = 0.92f),
                modifier = Modifier.clickable {
                    if (state.space == AppSpace.Aico) onNewChat()
                    else onNavigate(AppDestination.ComfyWorkflows)
                },
            ) {
                Row(
                    Modifier
                        .height(48.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Icon(
                        if (state.space == AppSpace.Aico) Icons.Outlined.Edit else Icons.Outlined.UploadFile,
                        null,
                        tint = colors.text,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        if (state.space == AppSpace.Aico) "聊天" else "导入",
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            AicoGlassCircle(
                icon = Icons.Outlined.Settings,
                contentDescription = "设置",
                onClick = {
                    if (state.space == AppSpace.Aico) {
                        onNavigate(AppDestination.Settings)
                    } else {
                        onOpenSpace(AppSpace.Aico)
                        onNavigate(AppDestination.Settings)
                    }
                },
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun DrawerHeading(title: String, top: androidx.compose.ui.unit.Dp) {
    Text(
        title,
        modifier = Modifier.padding(top = top, bottom = 6.dp),
        color = LocalAicoColors.current.secondary,
        fontSize = 12.sp,
    )
}

@Composable
private fun DrawerDestination(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    trailingChevron: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = colors.text,
            modifier = Modifier.size(21.dp),
        )
        Text(
            title,
            modifier = Modifier.weight(1f),
            color = colors.text,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
        if (trailingChevron) {
            Icon(
                Icons.Outlined.ChevronRight,
                null,
                tint = colors.secondary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}
