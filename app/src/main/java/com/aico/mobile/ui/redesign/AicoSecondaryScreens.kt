package com.aico.mobile.ui.redesign

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.components.AicoGlassCircle
import com.aico.mobile.ui.redesign.components.AicoGlassGroup
import com.aico.mobile.ui.redesign.components.AicoSettingsRow
import com.aico.mobile.ui.redesign.components.AicoSwitch
import com.aico.mobile.ui.redesign.components.AicoRowAction
import com.aico.mobile.ui.redesign.components.MutedLabel
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.PreviewArtwork
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.kyant.backdrop.Backdrop

@Composable
fun AicoGalleryScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    val items = if (favoritesOnly) PreviewData.gallery.filter { it.favorite } else PreviewData.gallery
    val selectedItem = items.firstOrNull { it.id == selected }

    Box(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        Column(Modifier.fillMaxSize()) {
            PageTopBar(
                title = "图片",
                backdrop = backdrop,
                onMenu = onMenu,
                actionIcon = Icons.Outlined.MoreHoriz,
                actionDescription = "图片选项",
                onAction = { onNotice("批量管理将在阶段 2 接入") },
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AicoSpacing.screen, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                FilterChip("全部", !favoritesOnly) { favoritesOnly = false }
                FilterChip("收藏", favoritesOnly) { favoritesOnly = true }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = AicoSpacing.screen,
                    end = AicoSpacing.screen,
                    top = 6.dp,
                    bottom = 18.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                items(items, key = { it.id }) { item ->
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { selected = item.id },
                    ) {
                        PreviewArtwork(item.art, Modifier.fillMaxSize())
                        if (item.favorite) {
                            Icon(
                                Icons.Outlined.FavoriteBorder,
                                contentDescription = "已收藏",
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(7.dp)
                                    .size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        selectedItem?.let { item ->
            BackHandler { selected = null }
            AicoMediaViewerOverlay(
                item = item,
                onClose = { selected = null },
                onNotice = onNotice,
            )
        }
    }
}

@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.accent else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        color = if (selected) Color.White else colors.secondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun AicoMediaViewerOverlay(
    item: PreviewGalleryItem,
    onClose: () -> Unit,
    onNotice: (String) -> Unit,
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
            AicoGlassCircle(
                Icons.Outlined.Close,
                "关闭",
                onClose,
                backdrop = null,
            )
            Text(
                "暖光工作台",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AicoGlassCircle(
                    Icons.Outlined.Share,
                    "分享",
                    { onNotice("系统分享将在阶段 2 接入") },
                    backdrop = null,
                )
                AicoGlassCircle(
                    Icons.Outlined.Download,
                    "保存",
                    { onNotice("保存到相册将在阶段 2 接入") },
                    backdrop = null,
                )
            }
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            PreviewArtwork(item.art, Modifier.fillMaxWidth().aspectRatio(1f))
        }
        Text(
            "星野写实 v3 · 1024 × 1024",
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AicoConnectionScreen(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = "连接设备",
            backdrop = backdrop,
            onMenu = onMenu,
        )
        ScannerPreview(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = AicoSpacing.screen, vertical = 8.dp)
                .aspectRatio(1.12f)
                .clip(RoundedCornerShape(26.dp)),
        )
        Text(
            "扫描 Aico 桌面端或 ComfyUI 连接码\n自动识别连接类型",
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            color = colors.secondary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
        )
        ConnectionRow(
            "Aico 桌面端",
            "Agent 聊天、MCP 与生图回传",
            Icons.Outlined.Dns,
        ) { onNotice("扫码配对将在阶段 2 接入") }
        SectionDivider(Modifier.padding(horizontal = AicoSpacing.screen))
        ConnectionRow(
            "ComfyUI 工作台",
            "工作流、队列与作品管理",
            Icons.Outlined.QrCodeScanner,
        ) { onNotice("直连配对将在阶段 3 接入") }
        Spacer(Modifier.weight(1f))
        Text(
            "手动输入地址",
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNotice("手动连接将在阶段 2 接入") }
                .padding(20.dp),
            color = colors.text,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ScannerPreview(modifier: Modifier) {
    val colors = LocalAicoColors.current
    Box(
        modifier.background(colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val lineColor = Color.White.copy(alpha = 0.82f)
            val inset = size.minDimension * 0.2f
            val corner = size.minDimension * 0.1f
            val stroke = 2.5.dp.toPx()
            drawLine(lineColor, Offset(inset, inset + corner), Offset(inset, inset), stroke, StrokeCap.Round)
            drawLine(lineColor, Offset(inset, inset), Offset(inset + corner, inset), stroke, StrokeCap.Round)
            drawLine(
                lineColor,
                Offset(size.width - inset - corner, inset),
                Offset(size.width - inset, inset),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                lineColor,
                Offset(size.width - inset, inset),
                Offset(size.width - inset, inset + corner),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                lineColor,
                Offset(inset, size.height - inset - corner),
                Offset(inset, size.height - inset),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                lineColor,
                Offset(inset, size.height - inset),
                Offset(inset + corner, size.height - inset),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                lineColor,
                Offset(size.width - inset - corner, size.height - inset),
                Offset(size.width - inset, size.height - inset),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                lineColor,
                Offset(size.width - inset, size.height - inset),
                Offset(size.width - inset, size.height - inset - corner),
                stroke,
                StrokeCap.Round,
            )
            drawLine(
                Color(0xFF6E98FF),
                Offset(inset + 8.dp.toPx(), size.height * 0.45f),
                Offset(size.width - inset - 8.dp.toPx(), size.height * 0.45f),
                1.dp.toPx(),
                StrokeCap.Round,
            )
        }
        Icon(
            Icons.Outlined.QrCodeScanner,
            contentDescription = null,
            tint = colors.secondary,
            modifier = Modifier.size(58.dp),
        )
    }
}

@Composable
private fun ConnectionRow(
    title: String,
    supporting: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = AicoSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Icon(icon, null, tint = colors.text, modifier = Modifier.size(21.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = colors.text, fontSize = 15.sp)
            Text(supporting, color = colors.secondary, fontSize = 12.sp)
        }
        Icon(
            Icons.Outlined.ChevronRight,
            null,
            tint = colors.secondary,
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
fun AicoSettingsScreen(
    backdrop: Backdrop?,
    appearance: AppearanceMode,
    glassEnabled: Boolean,
    onCycleAppearance: () -> Unit,
    onGlassEnabled: (Boolean) -> Unit,
    onMenu: () -> Unit,
    onNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    val appearanceLabel = when (appearance) {
        AppearanceMode.System -> "跟随系统"
        AppearanceMode.Light -> "浅色"
        AppearanceMode.Dark -> "深色"
    }
    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar("设置", backdrop, onMenu)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = AicoSpacing.screen),
        ) {
            MutedLabel("外观", Modifier.padding(top = 18.dp, bottom = 4.dp))
            AicoSettingsRow(
                AicoRowAction(
                    title = "主题",
                    trailing = appearanceLabel,
                    onClick = onCycleAppearance,
                ),
            )
            SectionDivider()
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("液态玻璃效果", color = colors.text, fontSize = 15.sp)
                    Text(
                        "旧设备自动使用静态降级",
                        color = colors.secondary,
                        fontSize = 12.sp,
                    )
                }
                AicoSwitch(glassEnabled, onGlassEnabled)
            }
            SectionDivider()
            MutedLabel("连接", Modifier.padding(top = 24.dp, bottom = 4.dp))
            AicoSettingsRow(
                AicoRowAction(
                    icon = Icons.Outlined.Dns,
                    title = "连接与安全",
                    supporting = "Aico 桌面端 / ComfyUI",
                    onClick = { onNotice("连接管理将在阶段 2 接入") },
                ),
            )
            SectionDivider()
            MutedLabel("关于", Modifier.padding(top = 24.dp, bottom = 4.dp))
            AicoSettingsRow(
                AicoRowAction(
                    title = "Aico Android",
                    supporting = "阶段 1 界面预览",
                    onClick = { onNotice("当前为模拟数据的界面壳") },
                ),
            )
            Spacer(Modifier.weight(1f))
            Text(
                "阶段 1 仅用于确认布局与交互，真实聊天和 ComfyUI 将在后续阶段接入。",
                modifier = Modifier.padding(bottom = 20.dp),
                color = colors.secondary,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
}
