package com.aico.mobile.ui.redesign

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

@Immutable
data class AicoColors(
    val canvas: Color,
    val surface: Color,
    val raised: Color,
    val field: Color,
    val line: Color,
    val text: Color,
    val secondary: Color,
    val accent: Color,
    val userBubble: Color,
    val userText: Color,
    val success: Color,
    val glassTint: Color,
    val glassHighlight: Color,
)

private val DarkColors = AicoColors(
    canvas = Color.Black,
    surface = Color(0xFF1F1F1F),
    raised = Color(0xFF242424),
    field = Color(0xFF2A2A2A),
    line = Color.White.copy(alpha = 0.07f),
    text = Color.White,
    secondary = Color(0xFF919191),
    accent = Color(0xFF3863F2),
    userBubble = Color(0xFF04055F),
    userText = Color.White,
    success = Color(0xFF43D6A0),
    glassTint = Color.Black.copy(alpha = 0.18f),
    glassHighlight = Color.White.copy(alpha = 0.12f),
)

private val LightColors = AicoColors(
    canvas = Color.White,
    surface = Color(0xFFF4F4F5),
    raised = Color(0xFFEAEAEC),
    field = Color(0xFFF1F1F3),
    line = Color.Black.copy(alpha = 0.08f),
    text = Color(0xFF111112),
    secondary = Color(0xFF73737A),
    accent = Color(0xFF3863F2),
    userBubble = Color(0x143863F2),
    userText = Color(0xFF2449C7),
    success = Color(0xFF12805C),
    glassTint = Color.White.copy(alpha = 0.34f),
    glassHighlight = Color.White.copy(alpha = 0.8f),
)

val LocalAicoColors = staticCompositionLocalOf { DarkColors }

object AicoSpacing {
    val screen = 16.dp
    val topBarHeight = 54.dp
    val touchTarget = 48.dp
    val drawerWidth = 310.dp
    val drawerMaxInset = 72.dp
}

val AicoBubbleShape = RoundedCornerShape(22.dp)
val AicoComposerShape = RoundedCornerShape(28.dp)
val AicoCardShape = RoundedCornerShape(26.dp)
val AicoFieldShape = RoundedCornerShape(14.dp)
val AicoPillShape = RoundedCornerShape(999.dp)

private val AicoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AicoTypography = Typography().run {
    copy(
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 25.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.4).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 23.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    )
}

@Composable
fun resolveAicoDarkTheme(appearance: AppearanceMode): Boolean = when (appearance) {
    AppearanceMode.System -> isSystemInDarkTheme()
    AppearanceMode.Light -> false
    AppearanceMode.Dark -> true
}

@Composable
fun AicoRedesignTheme(
    appearance: AppearanceMode,
    content: @Composable () -> Unit,
) {
    val dark = resolveAicoDarkTheme(appearance)
    val colors = if (dark) DarkColors else LightColors
    val materialColors = if (dark) {
        darkColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            background = colors.canvas,
            onBackground = colors.text,
            surface = colors.canvas,
            onSurface = colors.text,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.secondary,
            outline = colors.line,
        )
    } else {
        lightColorScheme(
            primary = colors.accent,
            onPrimary = Color.White,
            background = colors.canvas,
            onBackground = colors.text,
            surface = colors.canvas,
            onSurface = colors.text,
            surfaceVariant = colors.surface,
            onSurfaceVariant = colors.secondary,
            outline = colors.line,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalAicoColors provides colors) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = AicoTypography,
            shapes = AicoShapes,
            content = content,
        )
    }
}
