package com.aico.mobile.ui.comfyui

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoScreenBackground
import com.aico.mobile.ui.components.liquidGlass
import com.aico.mobile.ui.components.liquidLens
import com.aico.mobile.ui.components.rememberAicoBackdrop
import com.aico.mobile.ui.mode.ModePill
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.components.jellyCapsule
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassTint
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoJellyInk
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.ui.theme.AicoShapePill
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

internal enum class ComfyTab(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Generate("生成", ComfyNavIcons.Spark, ComfyNavIcons.SparkSolid),
    Library("工作流", ComfyNavIcons.Flow, ComfyNavIcons.FlowSolid),
    Models("参数", ComfyNavIcons.Layers, ComfyNavIcons.LayersSolid),
    Settings("设置", ComfyNavIcons.Sliders, ComfyNavIcons.SlidersSolid),
}

@Composable
fun ComfyUiShell(
    graph: AppGraph,
    onOpenModeSheet: (com.kyant.backdrop.Backdrop) -> Unit,
) {
    val connection by graph.comfy.connection.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("comfyui_workspace", Context.MODE_PRIVATE) }
    var tab by rememberSaveable {
        mutableStateOf(
            runCatching {
                ComfyTab.valueOf(prefs.getString("lastTab", ComfyTab.Generate.name).orEmpty())
            }.getOrDefault(ComfyTab.Generate),
        )
    }
    LaunchedEffect(tab) { prefs.edit().putString("lastTab", tab.name).apply() }
    var galleryOpen by rememberSaveable { mutableStateOf(false) }
    var libraryImportTick by remember { mutableStateOf(0) }

    val backdrop = rememberAicoBackdrop()
    val bottomBarVisible = connection != null && !galleryOpen
    Box(Modifier.fillMaxSize()) {
        if (galleryOpen) {
            // Keep the gallery outside the shell's layerBackdrop: rendering glass
            // buttons inside the same animated layer recursed in libhwui and
            // killed the process when opening the gallery.
            AicoScreenBackground()
            ComfyGalleryScreen(
                graph = graph,
                onBack = { galleryOpen = false },
                onUseAsReference = {
                    galleryOpen = false
                    tab = ComfyTab.Generate
                },
            )
        } else {
            Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
                AicoScreenBackground()
                val screenKey = if (connection == null) "connect" else tab.name
                AnimatedContent(
                    targetState = screenKey,
                    transitionSpec = {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                    },
                    label = "comfy-screen",
                    modifier = Modifier.fillMaxSize(),
                ) { key ->
                    if (key == "connect") {
                        ComfyConnectScreen(graph)
                    } else {
                        when (ComfyTab.valueOf(key)) {
                            ComfyTab.Generate -> ComfyGenerateScreen(
                                graph = graph,
                                backdrop = backdrop,
                                onOpenLibrary = { tab = ComfyTab.Library },
                            )
                            ComfyTab.Library -> ComfyWorkflowLibraryScreen(
                                graph = graph,
                                onOpenGenerate = { tab = ComfyTab.Generate },
                                importTick = libraryImportTick,
                                onImportTickHandled = { libraryImportTick = 0 },
                            )
                            ComfyTab.Models -> ComfyModelsScreen(
                                graph = graph,
                                onOpenLibrary = { tab = ComfyTab.Library },
                                onOpenGenerate = { tab = ComfyTab.Generate },
                            )
                            ComfyTab.Settings -> ComfySettingsScreen(
                                graph = graph,
                                onOpenModeSheet = { onOpenModeSheet(backdrop) },
                                onOpenLibrary = { tab = ComfyTab.Library },
                            )
                        }
                    }
                }
            }
            ComfyTopBar(
                backdrop = backdrop,
                onOpenModeSheet = { onOpenModeSheet(backdrop) },
                onGallery = { galleryOpen = true },
            )
            if (bottomBarVisible) {
                ComfyBottomBar(
                    backdrop = backdrop,
                    tab = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
                if (tab == ComfyTab.Library) {
                    // Drawn after the bar so the centre action sits on top of it,
                    // and outside the layer so its glass is not self-sampling.
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 90.dp),
                    ) {
                        AicoCircleIconButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = "导入自定义 API 工作流",
                            onClick = { libraryImportTick++ },
                            backdrop = backdrop,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ComfyTopBar(
    backdrop: Backdrop,
    onOpenModeSheet: () -> Unit,
    onGallery: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModePill(label = "Comfy", onClick = onOpenModeSheet, backdrop = backdrop)
        Spacer(Modifier.weight(1f))
        AicoCircleIconButton(
            icon = Icons.Outlined.PhotoLibrary,
            contentDescription = "画廊",
            onClick = onGallery,
            backdrop = backdrop,
        )
    }
}

@Composable
private fun ComfyBottomBar(
    backdrop: Backdrop,
    tab: ComfyTab,
    onSelect: (ComfyTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = ComfyTab.entries
    val dark = com.aico.mobile.ui.theme.AicoThemeState.mode ==
        com.aico.mobile.ui.theme.AicoThemeMode.Dark
    AicoLiquidBottomTabs(
        selectedTabIndex = { tabs.indexOf(tab).coerceAtLeast(0) },
        onTabSelected = { onSelect(tabs[it]) },
        backdrop = backdrop,
        tabsCount = tabs.size,
        accentColor = AicoAccent,
        contentColor = AicoText,
        containerColor = if (dark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.42f),
        isLightTheme = !dark,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        tabs.forEachIndexed { index, item ->
            AicoLiquidBottomTab(onClick = { onSelect(item) }, selected = tab == item) {
                Icon(
                    if (tab == item) item.selectedIcon else item.icon,
                    contentDescription = item.label,
                    tint = if (tab == item) AicoAccent else AicoText,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    item.label,
                    color = if (tab == item) AicoAccent else AicoText,
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

internal val ComfyContentPadding = 20.dp
internal val ComfyBottomSpace = 128.dp

@Composable
internal fun comfyTopInset(): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp

@Composable
internal fun ComfySpacer(height: Int) {
    Spacer(Modifier.height(height.dp))
}
