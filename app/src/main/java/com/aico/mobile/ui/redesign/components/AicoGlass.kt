package com.aico.mobile.ui.redesign.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.GlassTier
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * Hosts a Backdrop layer using the public AndroidLiquidGlass API. Static tier
 * devices receive the same layout with an opaque translucency, never a blur.
 */
@Composable
fun AicoGlassHost(
    glassEnabled: Boolean,
    content: @Composable (backdrop: Backdrop?) -> Unit,
) {
    val tier = GlassTier.forSdk(Build.VERSION.SDK_INT)
    if (!glassEnabled || tier == GlassTier.Static) {
        Box(Modifier.fillMaxSize().background(LocalAicoColors.current.canvas)) {
            content(null)
        }
        return
    }

    val backdrop = rememberLayerBackdrop()
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(LocalAicoColors.current.canvas),
        )
        content(backdrop)
    }
}

@Composable
fun AicoGlassCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    size: Dp = AicoSpacing.touchTarget,
    iconSize: Dp = 21.dp,
) {
    val colors = LocalAicoColors.current
    val tier = GlassTier.forSdk(Build.VERSION.SDK_INT)
    val shape = CircleShape
    Box(
        modifier
            .size(size)
            .then(
                if (backdrop != null && tier != GlassTier.Static) {
                    Modifier.aicoGlass(backdrop, tier, shape, colors.glassTint)
                } else {
                    Modifier
                        .background(colors.surface, shape)
                        .border(1.dp, colors.line, shape)
                },
            )
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = colors.text,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun AicoGlassGroup(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = LocalAicoColors.current
    val tier = GlassTier.forSdk(Build.VERSION.SDK_INT)
    val shape = AicoPillShape
    Row(
        modifier
            .then(
                if (backdrop != null && tier != GlassTier.Static) {
                    Modifier.aicoGlass(backdrop, tier, shape, colors.glassTint)
                } else {
                    Modifier
                        .background(colors.surface, shape)
                        .border(1.dp, colors.line, shape)
                },
            )
            .clip(shape),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun AicoGlassCapsule(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    tint: Color = LocalAicoColors.current.glassTint,
    shape: Shape = RoundedCornerShape(999.dp),
    content: @Composable () -> Unit,
) {
    val tier = GlassTier.forSdk(Build.VERSION.SDK_INT)
    Box(
        modifier
            .then(
                if (backdrop != null && tier != GlassTier.Static) {
                    Modifier.aicoGlass(backdrop, tier, shape, tint)
                } else {
                    Modifier
                        .background(tint, shape)
                        .border(1.dp, LocalAicoColors.current.line, shape)
                },
            )
            .clip(shape),
    ) {
        content()
    }
}

@Composable
fun Modifier.aicoGlass(
    backdrop: Backdrop,
    tier: GlassTier,
    shape: Shape,
    tint: Color,
): Modifier = drawBackdrop(
    backdrop = backdrop,
    shape = { shape },
    effects = {
        vibrancy()
        blur(8f.dp.toPx())
        if (tier == GlassTier.Full) {
            lens(14f.dp.toPx(), 24f.dp.toPx())
        }
    },
    onDrawSurface = {
        drawRect(tint)
    },
).border(1.dp, LocalAicoColors.current.glassHighlight, shape)
