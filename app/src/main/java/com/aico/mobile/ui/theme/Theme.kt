package com.aico.mobile.ui.theme

import android.app.Activity
import android.content.Context
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class AicoThemeMode { Light, Dark }

object AicoThemeState {
    private const val PREFS = "aico_ui"
    private const val KEY = "themeMode"
    private const val MIGRATION = "themeMigration"

    var mode by mutableStateOf(AicoThemeMode.Dark)
        private set

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getInt(MIGRATION, 0) < 1) {
            prefs.edit()
                .putString(KEY, AicoThemeMode.Dark.name)
                .putInt(MIGRATION, 1)
                .apply()
            mode = AicoThemeMode.Dark
            return
        }
        val saved = prefs.getString(KEY, null)
        mode = runCatching { AicoThemeMode.valueOf(saved.orEmpty()) }
            .getOrDefault(AicoThemeMode.Dark)
    }

    fun setMode(context: Context, value: AicoThemeMode) {
        mode = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, value.name)
            .apply()
    }
}

/**
 * Legacy token names are kept as top-level getters because screens and default
 * arguments use them directly; [AicoTheme] swaps the palette in place.
 */
private data class AicoPalette(
    val background: Color,
    val surface: Color,
    val card: Color,
    val elevated: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val accent: Color,
    val onAccent: Color,
    val danger: Color,
    val dangerSoft: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val pressed: Color,
    val overlay: Color,
    val scrim: Color,
    val glassBaseTop: Color,
    val glassBaseBottom: Color,
    val glassGlow: Color,
    val glassWarm: Color,
    val glassTint: Color,
    val glassCardTint: Color,
    val glassSheetTint: Color,
    val glassPanelTint: Color,
    val glassBorder: Color,
    val glassHairline: Color,
    val contentCard: Color,
    val contentField: Color,
    val contentBorder: Color,
    val jellyTop: Color,
    val jellyBottom: Color,
    val jellyBorder: Color,
    val jellyInk: Color,
)

private val LightPalette = AicoPalette(
    background = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    card = Color(0xFFF4F4F6),
    elevated = Color(0xFFFAFAFB),
    border = Color(0xFFE3E3E6),
    text = Color(0xFF000000),
    muted = Color(0xFF6E6E76),
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    accent = Color(0xFF0088FF),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFD92D20),
    dangerSoft = Color(0xFFFDECEA),
    success = Color(0xFF12805C),
    successSoft = Color(0xFFE7F5EF),
    warning = Color(0xFFB26A00),
    warningSoft = Color(0xFFFFF4E5),
    pressed = Color(0x0F000000),
    overlay = Color(0x59000000),
    scrim = Color(0x99000000),
    glassBaseTop = Color(0xFFF4F6FA),
    glassBaseBottom = Color(0xFFE4E9EF),
    glassGlow = Color(0x80FFFFFF),
    glassWarm = Color(0x24FFDCC2),
    glassTint = Color(0x4DFFFFFF),
    glassCardTint = Color(0xA6FFFFFF),
    glassSheetTint = Color(0xE8FFFFFF),
    glassPanelTint = Color(0xC4FFFFFF),
    glassBorder = Color(0x338A8F98),
    glassHairline = Color(0x338A8F98),
    contentCard = Color(0xFFFFFFFF),
    contentField = Color(0xFFECECF1),
    contentBorder = Color(0x1F000000),
    jellyTop = Color(0xD9F7F7F8),
    jellyBottom = Color(0xCCE7E7EA),
    jellyBorder = Color(0x35858A93),
    jellyInk = Color(0xFF202024),
)

private val DarkPalette = AicoPalette(
    background = Color(0xFF000000),
    surface = Color(0xFF101013),
    card = Color(0xFF1A1A1E),
    elevated = Color(0xFF212126),
    border = Color(0xFF2C2C32),
    text = Color(0xFFF5F5F7),
    muted = Color(0xFFA0A0A9),
    primary = Color(0xFFF5F5F7),
    onPrimary = Color(0xFF0B0B0D),
    accent = Color(0xFF0091FF),
    onAccent = Color(0xFFFFFFFF),
    danger = Color(0xFFFF6B63),
    dangerSoft = Color(0xFF3A1512),
    success = Color(0xFF4ED8A0),
    successSoft = Color(0xFF0F2A22),
    warning = Color(0xFFF2B45C),
    warningSoft = Color(0xFF33240F),
    pressed = Color(0x1AFFFFFF),
    overlay = Color(0x99000000),
    scrim = Color(0xB3000000),
    glassBaseTop = Color(0xFF17181C),
    glassBaseBottom = Color(0xFF0A0A0C),
    glassGlow = Color(0x1AFFFFFF),
    glassWarm = Color(0x14FFDCC2),
    glassTint = Color(0x12FFFFFF),
    glassCardTint = Color(0x24FFFFFF),
    glassSheetTint = Color(0xE818181D),
    glassPanelTint = Color(0xC416161B),
    glassBorder = Color(0x33FFFFFF),
    glassHairline = Color(0x26FFFFFF),
    contentCard = Color(0xF51C1C1E),
    contentField = Color(0xFF2C2C2E),
    contentBorder = Color(0x1FFFFFFF),
    jellyTop = Color(0xB31F1F24),
    jellyBottom = Color(0x99141417),
    jellyBorder = Color(0x2EFFFFFF),
    jellyInk = Color(0xFFF5F5F7),
)

private var currentPalette by mutableStateOf(DarkPalette)

val AicoBackground: Color get() = currentPalette.background
val AicoBlack: Color get() = currentPalette.background
val AicoSurface: Color get() = currentPalette.surface
val AicoCard: Color get() = currentPalette.card
val AicoElevated: Color get() = currentPalette.elevated
val AicoBorder: Color get() = currentPalette.border
val AicoText: Color get() = currentPalette.text
val AicoMuted: Color get() = currentPalette.muted
val AicoPrimary: Color get() = currentPalette.primary
val AicoOnPrimary: Color get() = currentPalette.onPrimary
val AicoAccent: Color get() = currentPalette.accent
val AicoOnAccent: Color get() = currentPalette.onAccent
val AicoDanger: Color get() = currentPalette.danger
val AicoDangerSoft: Color get() = currentPalette.dangerSoft
val AicoSuccess: Color get() = currentPalette.success
val AicoSuccessSoft: Color get() = currentPalette.successSoft
val AicoWarning: Color get() = currentPalette.warning
val AicoWarningSoft: Color get() = currentPalette.warningSoft
val AicoPressed: Color get() = currentPalette.pressed
val AicoOverlay: Color get() = currentPalette.overlay
val AicoScrim: Color get() = currentPalette.scrim

val AicoGlassBaseTop: Color get() = currentPalette.glassBaseTop
val AicoGlassBaseBottom: Color get() = currentPalette.glassBaseBottom
val AicoGlassGlow: Color get() = currentPalette.glassGlow
val AicoGlassWarm: Color get() = currentPalette.glassWarm
val AicoGlassTint: Color get() = currentPalette.glassTint
val AicoGlassCardTint: Color get() = currentPalette.glassCardTint
val AicoGlassSheetTint: Color get() = currentPalette.glassSheetTint
val AicoGlassPanelTint: Color get() = currentPalette.glassPanelTint
val AicoGlassBorder: Color get() = currentPalette.glassBorder
val AicoGlassHairline: Color get() = currentPalette.glassHairline
val AicoContentCard: Color get() = currentPalette.contentCard
val AicoContentField: Color get() = currentPalette.contentField
val AicoContentBorder: Color get() = currentPalette.contentBorder
val AicoJellyTop: Color get() = currentPalette.jellyTop
val AicoJellyBottom: Color get() = currentPalette.jellyBottom
val AicoJellyBorder: Color get() = currentPalette.jellyBorder

/** Content color for the themed selected-tab capsule. */
val AicoJellyInk: Color get() = currentPalette.jellyInk

/** Shared radii: chat bubble 20, card 24, composer 28, image thumb 12. */
val AicoRadiusBubble = 20.dp
val AicoRadiusCard = 24.dp
val AicoRadiusComposer = 28.dp
val AicoRadiusImage = 12.dp
val AicoRadiusPanel = 20.dp
val AicoRadiusField = 14.dp
val AicoShapePill = RoundedCornerShape(999.dp)
val AicoCardPadding = 16.dp
val AicoGridGap = 8.dp
val AicoTopControlHeight = 44.dp
val AicoControlHeight = 48.dp

private fun aicoColorScheme(p: AicoPalette, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = p.primary,
        onPrimary = p.onPrimary,
        primaryContainer = p.card,
        onPrimaryContainer = p.text,
        secondary = p.muted,
        onSecondary = p.onPrimary,
        secondaryContainer = p.card,
        onSecondaryContainer = p.text,
        background = p.background,
        onBackground = p.text,
        surface = p.surface,
        onSurface = p.text,
        surfaceVariant = p.card,
        onSurfaceVariant = p.muted,
        surfaceTint = p.background,
        inverseSurface = if (dark) Color(0xFFE6E6EA) else Color(0xFF1B1B1F),
        inverseOnSurface = if (dark) Color(0xFF1B1B1F) else Color(0xFFF5F5F7),
        inversePrimary = p.primary,
        outline = p.border,
        outlineVariant = p.border.copy(alpha = 0.6f),
        error = p.danger,
        onError = p.onPrimary,
        errorContainer = p.dangerSoft,
        onErrorContainer = p.danger,
        scrim = Color.Black,
        surfaceBright = if (dark) p.elevated else Color.White,
        surfaceDim = if (dark) p.background else Color(0xFFF0F0F2),
        surfaceContainerLowest = if (dark) Color(0xFF08080A) else Color.White,
        surfaceContainerLow = if (dark) p.surface else Color(0xFFFAFAFA),
        surfaceContainer = if (dark) p.card else Color(0xFFF7F7F8),
        surfaceContainerHigh = p.card,
        surfaceContainerHighest = if (dark) p.elevated else Color(0xFFECECEE),
    )
}

private val AicoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(AicoRadiusBubble),
    extraLarge = RoundedCornerShape(AicoRadiusCard),
)

private val AicoTypography = Typography().run {
    copy(
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 25.sp,
            letterSpacing = 0.1.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 21.sp,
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
            fontSize = 22.sp,
            lineHeight = 28.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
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
            fontSize = 14.sp,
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
fun AicoTheme(content: @Composable () -> Unit) {
    val dark = AicoThemeState.mode == AicoThemeMode.Dark
    val palette = if (dark) DarkPalette else LightPalette
    currentPalette = palette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.setBackgroundDrawable(ColorDrawable(palette.background.toArgb()))
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(
        colorScheme = aicoColorScheme(palette, dark),
        shapes = AicoShapes,
        typography = AicoTypography,
        content = content,
    )
}
