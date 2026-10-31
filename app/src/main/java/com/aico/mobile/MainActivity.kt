package com.aico.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aico.mobile.ui.AicoApp
import com.aico.mobile.ui.theme.AicoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        window.isNavigationBarContrastEnforced = false
        val graph = (application as AicoApplication).graph
        setContent {
            AicoTheme {
                AicoApp(graph)
            }
        }
    }
}
