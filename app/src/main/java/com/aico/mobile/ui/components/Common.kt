package com.aico.mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aico.mobile.ui.theme.AicoBlack
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoPressed
import com.aico.mobile.ui.theme.AicoRadiusPanel
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoTopControlHeight
import com.kyant.backdrop.Backdrop

@Composable
fun LoadingOverlay(label: String) {
    Box(
        Modifier
            .fillMaxSize()
            .background(AicoBlack.copy(alpha = 0.82f))
            // Swallow touches so the screen underneath cannot be tapped while busy.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
    ) {
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(label, color = AicoText)
        }
    }
}

/**
 * Milky glass dialog used across both modes. The window is transparent so the
 * dark background stays visible through the tint and the hairline perimeter.
 */
@Composable
fun AicoGlassDialog(
    onDismissRequest: () -> Unit,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val scrim = remember { MutableInteractionSource() }
        val surface = remember { MutableInteractionSource() }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.12f))
                .imePadding()
                .clickable(
                    interactionSource = scrim,
                    indication = null,
                    onClick = onDismissRequest,
                )
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .glassSheet(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = surface,
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                title?.let {
                    Box(Modifier.padding(bottom = if (text != null) 10.dp else 0.dp)) { it() }
                }
                text?.invoke()
                Row(
                    Modifier.fillMaxWidth().padding(top = 18.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dismissButton?.let { Box(Modifier.padding(end = 4.dp)) { it() } }
                    confirmButton()
                }
            }
        }
    }
}

@Composable
fun ErrorDialog(message: String, onDismiss: () -> Unit) {
    AicoGlassDialog(
        onDismissRequest = onDismiss,
        title = { Text("连接失败", color = AicoText) },
        text = { Text(message, color = AicoMuted) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("知道了") }
        },
    )
}

@Composable
fun StatusPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium)
    }
}

/** The 38dp white circular action used by both chat and ComfyUI top bars. */
@Composable
fun AicoCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    backdrop: Backdrop? = null,
    underlay: Color? = null,
) {
    PressableBox(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(AicoTopControlHeight),
        shape = CircleShape,
        pressedScale = 0.9f,
        showOverlay = false,
    ) {
        Box(
            Modifier
                .size(AicoTopControlHeight)
                .align(Alignment.Center)
                // A solid base keeps a glass button that sits on a lighter card
                // as dark as one floating over the page background.
                .then(if (underlay != null) Modifier.background(underlay, CircleShape) else Modifier)
                .then(
                    if (backdrop != null) {
                        Modifier.liquidGlass(
                            backdrop = backdrop,
                            shape = CircleShape,
                            tint = AicoGlassTint,
                            blurRadius = 10.dp,
                            refractionHeight = 10.dp,
                            refractionAmount = 24.dp,
                        )
                    } else {
                        Modifier
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(
                                        AicoGlassCardTint.copy(alpha = 0.62f),
                                        AicoGlassTint.copy(alpha = 0.22f),
                                    ),
                                ),
                                CircleShape,
                            )
                            .border(1.dp, AicoGlassBorder.copy(alpha = 0.9f), CircleShape)
                    },
                )
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.matchParentSize().background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.03f),
                        ),
                    ),
                ),
            )
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = AicoText,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/** Consistent connected/disconnected indicator: soft halo plus solid core. */
@Composable
fun AicoStatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(10.dp)
            .background(color.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(6.dp).background(color, CircleShape))
    }
}

/**
 * Clickable surface with a subtle scale and hover overlay. Used for cards and
 * gallery tiles so the press feedback feels identical across the direct mode.
 */
@Composable
@OptIn(ExperimentalFoundationApi::class)
fun PressableBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(AicoRadiusPanel),
    pressedScale: Float = 0.97f,
    showOverlay: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale = remember { Animatable(1f) }
    LaunchedEffect(pressed) {
        scale.animateTo(
            if (pressed) pressedScale else 1f,
            spring(dampingRatio = 0.66f, stiffness = 420f),
        )
    }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .clip(shape)
            .hoverable(interaction, enabled = enabled)
            .then(
                if (onLongClick != null) {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        enabled = enabled,
                        onLongClick = onLongClick,
                        onClick = onClick,
                    )
                } else {
                    Modifier.clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        enabled = enabled,
                        onClick = onClick,
                    )
                },
            ),
    ) {
        content()
        if (showOverlay && (hovered || pressed)) {
            Box(Modifier.matchParentSize().background(AicoPressed))
        }
    }
}
