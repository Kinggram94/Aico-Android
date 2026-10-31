package com.aico.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.ui.comfyui.ComfyUiShell
import com.aico.mobile.ui.home.HomeShell
import com.aico.mobile.ui.mode.AppMode
import com.aico.mobile.ui.mode.AppModeSheet
import com.aico.mobile.ui.pair.PairFlow
import com.aico.mobile.ui.theme.AicoBlack

@Composable
fun AicoApp(graph: AppGraph) {
    val active by graph.active.collectAsStateWithLifecycle()
    var ready by remember { mutableStateOf(false) }
    var entryMode by rememberSaveable { mutableStateOf<AppMode?>(null) }
    var showModeSheet by remember { mutableStateOf(false) }
    var modeSheetBackdrop by remember { mutableStateOf<com.kyant.backdrop.Backdrop?>(null) }

    LaunchedEffect(Unit) {
        if (!ready) {
            graph.restore()
            ready = true
        }
    }

    when {
        !ready -> Box(
            Modifier.fillMaxSize().background(AicoBlack),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        active != null -> HomeShell(graph)
        entryMode == null -> ModeLandingScreen(
            onAico = { entryMode = AppMode.Aico },
            onComfyUi = { entryMode = AppMode.ComfyUi },
        )
        entryMode == AppMode.Aico -> PairFlow(
            graph = graph,
            onConnected = {},
            onSwitchMode = { entryMode = AppMode.ComfyUi },
        )
        else -> ComfyUiShell(
            graph = graph,
            onOpenModeSheet = { backdrop ->
                modeSheetBackdrop = backdrop
                showModeSheet = true
            },
        )
    }

    if (showModeSheet) {
        AppModeSheet(
            current = entryMode ?: AppMode.ComfyUi,
            onSelect = { selected ->
                entryMode = selected
                showModeSheet = false
            },
            onDismiss = { showModeSheet = false },
            backdrop = modeSheetBackdrop,
        )
    }
}
