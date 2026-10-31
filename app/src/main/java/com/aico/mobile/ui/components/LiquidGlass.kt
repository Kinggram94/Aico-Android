package com.aico.mobile.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.aico.mobile.ui.theme.AicoGlassBaseBottom
import com.aico.mobile.ui.theme.AicoGlassBaseTop
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassHairline
import com.aico.mobile.ui.theme.AicoJellyBorder
import com.aico.mobile.ui.theme.AicoJellyBottom
import com.aico.mobile.ui.theme.AicoJellyTop
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentCard
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoGlassGlow
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoGlassWarm
import com.aico.mobile.ui.theme.AicoRadiusPanel

/** Backdrop for one shell: glass controls sample the light page + content behind them. */
@Composable
fun rememberAicoBackdrop(): LayerBackdrop = rememberLayerBackdrop {
    drawAicoGlassBackground()
    drawContent()
}

@Composable
fun AicoGlassBackground(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        drawAicoGlassBackground()
    }
}

private fun DrawScope.drawAicoGlassBackground() {
    drawRect(
        Brush.linearGradient(
            colors = listOf(AicoGlassBaseTop, AicoGlassBaseBottom),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
    )
    drawCircle(
        color = AicoGlassGlow,
        radius = size.minDimension * 0.62f,
        center = Offset(size.width * 0.82f, size.height * 0.08f),
    )
    drawCircle(
        color = AicoGlassWarm,
        radius = size.minDimension * 0.48f,
        center = Offset(size.width * 0.08f, size.height * 0.92f),
    )
}

/**
 * Real liquid-glass surface powered by Backdrop. Use it on controls that sit
 * outside the scrolling layer (top bar, bottom navigation, floating actions).
 */
fun Modifier.liquidGlass(
    backdrop: Backdrop,
    shape: Shape = RoundedCornerShape(AicoRadiusPanel),
    tint: Color = AicoGlassTint,
    blurRadius: Dp = 10.dp,
    refractionHeight: Dp = 14.dp,
    refractionAmount: Dp = 24.dp,
    depthEffect: Boolean = true,
    chromaticAberration: Boolean = false,
    showHighlight: Boolean = true,
): Modifier {
    val effects: com.kyant.backdrop.BackdropEffectScope.() -> Unit = {
        vibrancy()
        blur(blurRadius.toPx())
        lens(
            refractionHeight = refractionHeight.toPx(),
            refractionAmount = refractionAmount.toPx(),
            depthEffect = depthEffect,
            chromaticAberration = chromaticAberration,
        )
    }
    return if (showHighlight) {
        drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = effects,
            onDrawSurface = {
                drawRect(
                    Brush.verticalGradient(
                        listOf(tint, tint.copy(alpha = tint.alpha * 0.68f)),
                    ),
                )
            },
        )
    } else {
        drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = effects,
            highlight = null,
            onDrawSurface = {
                drawRect(
                    Brush.verticalGradient(
                        listOf(tint, tint.copy(alpha = tint.alpha * 0.68f)),
                    ),
                )
            },
        )
    }
}

/** Clear pressed-state magnifier used by the floating tab bar. */
fun Modifier.liquidLens(
    backdrop: Backdrop,
    shape: Shape = CircleShape,
    tint: Color = Color.White.copy(alpha = 0.10f),
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 30.dp,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(1.dp.toPx())
        lens(
            refractionHeight = refractionHeight.toPx(),
            refractionAmount = refractionAmount.toPx(),
            depthEffect = true,
            chromaticAberration = false,
        )
    },
    highlight = { Highlight.Default },
    shadow = null,
    onDrawSurface = { drawCircle(tint) },
    onDrawFront = {
        drawCircle(
            color = AicoGlassHairline,
            radius = size.minDimension / 2f - 0.5.dp.toPx(),
            style = Stroke(width = 0.8.dp.toPx()),
        )
    },
)

/**
 * Frosted surface for cards inside the scrolling layer. Backdrop cannot sample
 * itself without a loop, so inner cards use a translucent layered surface.
 */
fun Modifier.glassCard(
    shape: Shape = RoundedCornerShape(AicoRadiusPanel),
    tint: Color = AicoContentCard,
): Modifier = this
    .clip(shape)
    .background(tint, shape)
    .border(1.dp, AicoContentBorder, shape)

/** Dark jelly capsule for the selected bottom tab. */
fun Modifier.jellyCapsule(shape: Shape = RoundedCornerShape(24.dp)): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(listOf(AicoJellyTop, AicoJellyBottom)),
        shape,
    )
    .border(1.dp, AicoJellyBorder, shape)

/** Milky glass for sheets: less transparent so text stays readable over scrim. */
fun Modifier.glassSheet(
    shape: Shape = RoundedCornerShape(AicoRadiusPanel),
    tint: Color = AicoGlassSheetTint,
): Modifier = this
    .shadow(20.dp, shape, clip = false)
    .clip(shape)
    .background(
        Brush.verticalGradient(
            colors = listOf(tint, tint.copy(alpha = tint.alpha * 0.9f)),
        ),
        shape,
    )
    .border(1.dp, AicoGlassBorder, shape)