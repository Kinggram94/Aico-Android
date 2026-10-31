package com.aico.mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoThemeMode
import com.aico.mobile.ui.theme.AicoThemeState

/** Single dark-mode switch; dark is the default appearance. */
@Composable
fun ThemeModeSelector(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dark = AicoThemeState.mode == AicoThemeMode.Dark
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("深色模式", color = AicoText)
            Text(
                if (dark) "当前使用深色外观" else "关闭后切换为浅色外观",
                color = AicoMuted,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Switch(
            checked = dark,
            onCheckedChange = { enabled ->
                AicoThemeState.setMode(
                    context,
                    if (enabled) AicoThemeMode.Dark else AicoThemeMode.Light,
                )
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AicoAccent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = AicoMuted.copy(alpha = 0.45f),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
