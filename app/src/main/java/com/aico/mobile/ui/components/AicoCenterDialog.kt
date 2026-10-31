package com.aico.mobile.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import com.kyant.backdrop.Backdrop
import kotlinx.coroutines.launch

/**
 * Centered desktop-style popup with the same spring entrance used by the
 * liquid-glass reference. Content scrolls inside a fixed-height glass card so
 * long settings never turn into a full-screen sheet.
 */
@Composable
fun AicoCenterDialog(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    backdrop: Backdrop? = null,
    surfaceTint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    fun dismiss() {
        if (closing) return
        closing = true
        scope.launch {
            progress.animateTo(0f, tween(130))
            onDismissRequest()
        }
    }

    LaunchedEffect(Unit) {
        progress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 360f))
    }

    Dialog(
        onDismissRequest = { dismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val scrim = remember { MutableInteractionSource() }
        val surface = remember { MutableInteractionSource() }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxCardHeight = maxHeight * 0.84f
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f * progress.value))
                    .clickable(
                        interactionSource = scrim,
                        indication = null,
                        onClick = { dismiss() },
                    )
                    .padding(horizontal = 22.dp, vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxCardHeight)
                        .graphicsLayer {
                            alpha = progress.value
                            val scale = 0.9f + 0.1f * progress.value
                            scaleX = scale
                            scaleY = scale
                            translationY = (1f - progress.value) * 28.dp.toPx()
                        }
                        .then(
                            if (backdrop != null) {
                                Modifier.liquidGlass(
                                    backdrop = backdrop,
                                    shape = RoundedCornerShape(30.dp),
                                    tint = (surfaceTint ?: AicoGlassSheetTint).copy(
                                        alpha = if (
                                            com.aico.mobile.ui.theme.AicoThemeState.mode ==
                                            com.aico.mobile.ui.theme.AicoThemeMode.Dark
                                        ) 0.72f else 0.9f,
                                    ),
                                    blurRadius = 20.dp,
                                    refractionHeight = 22.dp,
                                    refractionAmount = 38.dp,
                                    chromaticAberration = true,
                                )
                            } else if (surfaceTint != null) {
                                Modifier
                                    .shadow(20.dp, RoundedCornerShape(30.dp), clip = false)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(surfaceTint, RoundedCornerShape(30.dp))
                                    .border(1.dp, AicoGlassBorder, RoundedCornerShape(30.dp))
                            } else {
                                Modifier.glassSheet(RoundedCornerShape(30.dp), AicoGlassSheetTint)
                            },
                        )
                        .clickable(
                            interactionSource = surface,
                            indication = null,
                            onClick = {},
                        )
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 20.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                title,
                                color = AicoText,
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    subtitle,
                                    color = AicoMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                            }
                        }
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AicoGlassCardTint)
                                .border(1.dp, AicoGlassBorder, CircleShape)
                                .clickable(onClick = { dismiss() }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "关闭",
                                tint = AicoText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 20.dp),
                    ) {
                        content()
                    }
                }
            }
        }
    }
}
