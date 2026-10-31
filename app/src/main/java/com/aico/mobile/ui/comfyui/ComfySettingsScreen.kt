package com.aico.mobile.ui.comfyui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.BuildConfig
import com.aico.mobile.R
import com.aico.mobile.ui.components.AicoGlassDialog
import com.aico.mobile.ui.components.AuthorCredits
import com.aico.mobile.ui.components.DonateIconEntry
import com.aico.mobile.ui.components.ThemeModeSelector
import com.aico.mobile.ui.theme.AicoAccent
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText
import kotlinx.coroutines.launch

@Composable
fun ComfySettingsScreen(
    graph: AppGraph,
    onOpenModeSheet: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val connection by graph.comfy.connection.collectAsStateWithLifecycle()
    val gallery by graph.comfy.gallery.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var working by remember { mutableStateOf<String?>(null) }
    var showDisconnect by remember { mutableStateOf(false) }
    var showClear by remember { mutableStateOf(false) }

    fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    }

    fun clear() {
        if (working != null) return
        scope.launch {
            working = "clear"
            graph.comfy.clearGallery().fold(
                onSuccess = {
                    showClear = false
                    toast("已清除本地生成记录")
                },
                onFailure = {
                    showClear = false
                    toast(it.comfyMessage("清除失败"))
                },
            )
            working = null
        }
    }

    fun disconnect() {
        if (working != null) return
        scope.launch {
            working = "disconnect"
            graph.comfy.clearConnection()
            showDisconnect = false
            working = null
        }
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ComfyContentPadding,
            end = ComfyContentPadding,
            top = comfyTopInset(),
            bottom = ComfyBottomSpace,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ComfyPageTitle(
                title = "设置",
                subtitle = "连接、外观与关于",
            )
        }
        item(key = "server") {
            ComfyServerConfigCard(
                graph = graph,
                onOpenLibrary = onOpenLibrary,
            )
        }
        item(key = "appearance") {
            ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ThemeModeSelector()
            }
        }
        item(key = "credits") {
            ComfyCard(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text("关于", color = AicoText, style = MaterialTheme.typography.titleSmall)
                AuthorCredits()
            }
        }
        item(key = "version") {
            Column(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DonateIconEntry(Modifier.padding(top = 4.dp))
                Text(
                    "Aico 手机版 ${BuildConfig.VERSION_NAME}",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    "交流学习群@1130548062",
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }

    if (showDisconnect) {
        AicoGlassDialog(
            onDismissRequest = { if (working == null) showDisconnect = false },
            title = { Text("断开连接", color = AicoText) },
            text = {
                Text(
                    "断开后需要重新填写地址才能生成。Aico 会话和聊天记录不受影响。",
                    color = AicoMuted,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = working == null,
                    onClick = { disconnect() },
                ) { Text("断开", color = AicoDanger) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisconnect = false },
                    enabled = working == null,
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }

    if (showClear) {
        AicoGlassDialog(
            onDismissRequest = { if (working == null) showClear = false },
            title = { Text("清除生成记录", color = AicoText) },
            text = {
                Text(
                    "删除本机保存的任务历史和下载的图片，不影响 ComfyUI 电脑上的文件。此操作无法撤销。",
                    color = AicoMuted,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = working == null,
                    onClick = { clear() },
                ) { Text("清除", color = AicoDanger) }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClear = false },
                    enabled = working == null,
                ) { Text("取消", color = AicoMuted) }
            },
        )
    }
}

@Composable
private fun ActionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = com.aico.mobile.ui.theme.AicoContentBorder,
    )
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    iconTint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            label,
            color = when {
                !enabled -> AicoMuted
                danger -> AicoDanger
                else -> AicoText
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
        trailing?.invoke()
    }
}
