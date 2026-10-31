package com.aico.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.components.AicoGlassBackground
import com.aico.mobile.ui.components.PressableBox
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

@Composable
fun ModeLandingScreen(onAico: () -> Unit, onComfyUi: () -> Unit) {
    val backdrop = rememberLayerBackdrop()
    val cardShape = RoundedCornerShape(28.dp)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AicoGlassBackground()
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AicoAccent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.86f, size.height * 0.44f),
                        radius = size.minDimension * 0.52f,
                    ),
                    radius = size.minDimension * 0.52f,
                    center = Offset(size.width * 0.86f, size.height * 0.44f),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.56f),
                        radius = size.minDimension * 0.40f,
                    ),
                    radius = size.minDimension * 0.40f,
                    center = Offset(size.width * 0.12f, size.height * 0.56f),
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 32.dp, bottom = 240.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "AICO",
                color = AicoMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 4.sp,
            )
            Text(
                "选择模式",
                color = AicoText,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                "两种模式各自保留连接与记录，可随时在顶部切换。",
                color = AicoMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            ModeCard(
                title = "Aico 模式",
                description = "连接电脑上的 Aico，聊天、附件与 Agent 生图。",
                backdrop = backdrop,
                cardShape = cardShape,
                onClick = onAico,
                icon = {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = null,
                        tint = AicoAccent,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )
            ModeCard(
                title = "Comfy 模式",
                description = "直连电脑上的 ComfyUI，导入 API 工作流、生成与画廊。",
                backdrop = backdrop,
                cardShape = cardShape,
                onClick = onComfyUi,
                icon = {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = AicoAccent,
                        modifier = Modifier.size(22.dp),
                    )
                },
            )
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    description: String,
    backdrop: com.kyant.backdrop.Backdrop,
    cardShape: RoundedCornerShape,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    PressableBox(
        onClick = onClick,
        shape = cardShape,
        pressedScale = 0.972f,
        showOverlay = false,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(
                backdrop = backdrop,
                shape = cardShape,
                tint = AicoGlassTint,
                blurRadius = 16.dp,
                refractionHeight = 20.dp,
                refractionAmount = 34.dp,
                chromaticAberration = false,
            ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .background(AicoAccent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Spacer(Modifier.width(16.dp))
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    title,
                    color = AicoText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    description,
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 19.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = AicoMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
