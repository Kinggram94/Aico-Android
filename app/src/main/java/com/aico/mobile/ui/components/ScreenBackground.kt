package com.aico.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aico.mobile.ui.theme.AicoBackground

@Composable
fun AicoScreenBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(AicoBackground))
}
