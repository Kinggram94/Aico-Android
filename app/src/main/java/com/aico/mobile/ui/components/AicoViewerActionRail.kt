package com.aico.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.theme.AicoButtonTokens

data class AicoViewerAction(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit,
    val contentDescription: String = label,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val danger: Boolean = false,
)

/** Full-width viewer action rail: four equal targets with icon + label. */
@Composable
fun AicoViewerActionRail(
    actions: List<AicoViewerAction>,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(AicoButtonTokens.ViewerRailHeight)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.06f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(AicoButtonTokens.ActionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        actions.forEach { action ->
            val tint = if (action.danger) Color(0xFFFF6B63) else Color.White
            val alpha = if (action.enabled) 1f else 0.34f
            PressableBox(
                onClick = action.onClick,
                enabled = action.enabled && !action.loading,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                shape = shape,
                pressedScale = 0.94f,
                showOverlay = true,
            ) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (action.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AicoButtonTokens.ViewerIconSize),
                            strokeWidth = 2.dp,
                            color = Color.White,
                        )
                    } else {
                        Icon(
                            action.icon,
                            contentDescription = action.contentDescription,
                            tint = tint.copy(alpha = alpha),
                            modifier = Modifier.size(AicoButtonTokens.ViewerIconSize),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        action.label,
                        color = tint.copy(alpha = alpha),
                        fontSize = AicoButtonTokens.ViewerLabelSize,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
