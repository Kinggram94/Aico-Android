package com.aico.mobile.ui.mode

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aico.mobile.ui.components.AicoCenterDialog
import com.aico.mobile.ui.components.PressableBox
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoRadiusPanel
import com.aico.mobile.ui.theme.AicoText
import com.kyant.backdrop.Backdrop

enum class AppMode { Aico, ComfyUi }

/**
 * The one mode popup used by both top bars.
 *
 * Aico is chat-only: image generation in that mode goes through the Aico Agent.
 * ComfyUI is a direct connection to the user's own ComfyUI instance and keeps
 * its own connection/workflows, so switching never touches the Aico session.
 */
@Composable
fun AppModeSheet(
    current: AppMode,
    onSelect: (AppMode) -> Unit,
    onDismiss: () -> Unit,
    backdrop: Backdrop? = null,
) {
    AicoCenterDialog(
        onDismissRequest = onDismiss,
        title = "切换模式",
        subtitle = "两种模式各自保留连接与记录",
        backdrop = backdrop,
    ) {
        ModeOption(
            icon = Icons.Outlined.ChatBubbleOutline,
            title = "Aico 模式",
            subtitle = "和 Aico 对话；需要图片时交给 Aico Agent 生成",
            selected = current == AppMode.Aico,
            onClick = { onSelect(AppMode.Aico) },
        )
        ModeOption(
            icon = Icons.Outlined.AutoAwesome,
            title = "Comfy 模式",
            subtitle = "直连电脑上的 ComfyUI，运行自己的 API 工作流",
            selected = current == AppMode.ComfyUi,
            onClick = { onSelect(AppMode.ComfyUi) },
        )
    }
}

@Composable
private fun ModeOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(
        targetValue = if (selected) {
            AicoAccent.copy(alpha = 0.16f)
        } else {
            AicoGlassCardTint.copy(alpha = 0.18f)
        },
        animationSpec = tween(180),
        label = "mode-option",
    )
    PressableBox(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        shape = RoundedCornerShape(AicoRadiusPanel),
        pressedScale = 0.98f,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(background, RoundedCornerShape(AicoRadiusPanel))
                .border(
                    1.dp,
                    if (selected) AicoAccent.copy(alpha = 0.55f) else AicoGlassBorder.copy(alpha = 0.7f),
                    RoundedCornerShape(AicoRadiusPanel),
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) AicoAccent else AicoText,
                modifier = Modifier.size(22.dp),
            )
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    title,
                    color = if (selected) AicoAccent else AicoText,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    subtitle,
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (selected) {
                Box(
                    Modifier
                        .size(24.dp)
                        .background(AicoAccent, androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "当前模式",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
    }
}
