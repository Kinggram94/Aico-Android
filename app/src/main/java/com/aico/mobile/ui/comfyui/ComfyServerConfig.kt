package com.aico.mobile.ui.comfyui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfySavedServer
import com.aico.mobile.data.comfyui.discoverComfyServers
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import kotlinx.coroutines.launch

/**
 * Server setup with the same shape as the Comfy Workbench quick-start: address,
 * optional basic-auth credentials, test, saved servers and LAN discovery.
 */
@Composable
internal fun ComfyServerConfigCard(
    graph: AppGraph,
    onOpenLibrary: () -> Unit,
) {
    val connection by graph.comfy.connection.collectAsStateWithLifecycle()
    val savedServers by graph.comfy.savedServers.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var expanded by rememberSaveable { mutableStateOf(connection == null) }
    var showGuide by rememberSaveable { mutableStateOf(connection == null) }
    var showSaved by remember { mutableStateOf(false) }
    var url by rememberSaveable { mutableStateOf(DEFAULT_COMFY_URL) }
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<Pair<String, Color>?>(null) }
    var scanHits by remember { mutableStateOf<List<String>>(emptyList()) }
    var scanToken by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scanToken += 1
        } else {
            note = "需要允许访问本地网络才能自动查找；也可以手动填写地址。" to AicoWarning
        }
    }

    LaunchedEffect(connection) {
        val current = connection
        if (current == null) {
            expanded = true
            showGuide = true
        } else {
            url = current.baseUrl
            name = current.name
            username = current.username
            password = graph.comfy.savedPassword(
                ComfySavedServer(current.baseUrl, current.name, current.username, current.lastUsedAt),
            )
            expanded = false
            showGuide = false
        }
    }

    LaunchedEffect(scanToken) {
        if (scanToken == 0) return@LaunchedEffect
        busy = "scan"
        scanHits = emptyList()
        note = "正在查找局域网内的 ComfyUI…" to AicoMuted
        discoverComfyServers(context).fold(
            onSuccess = { result ->
                scanHits = result.urls.take(6)
                if (result.urls.isEmpty()) {
                    note = "在 ${result.subnet} 没找到服务器：请确认手机和电脑在同一 Wi-Fi、电脑已启动 ComfyUI、VPN 已关闭。" to
                        AicoWarning
                } else {
                    url = result.urls.first()
                    note = "发现 ${result.urls.size} 台，已填入第一台，点「测试连接」确认。" to AicoSuccess
                }
            },
            onFailure = { error ->
                note = if (error is SecurityException) {
                    "需要允许访问本地网络才能自动查找；也可以手动填写地址。" to AicoWarning
                } else {
                    (error.message ?: "自动查找失败") to AicoDanger
                }
            },
        )
        busy = null
    }

    fun startScan() {
        if (busy != null) return
        val needsPermission = Build.VERSION.SDK_INT >= 37 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_LOCAL_NETWORK,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        } else {
            scanToken += 1
        }
    }

    fun test() {
        if (busy != null) return
        scope.launch {
            busy = "test"
            note = null
            graph.comfy.testServer(url, username, password).fold(
                onSuccess = { latency ->
                    note = "连接成功 · 延迟 $latency ms" to AicoSuccess
                },
                onFailure = { error ->
                    val message = error.comfyMessage("连接测试失败")
                    note = if (message.contains("401") || message.contains("Unauthorized")) {
                        "需要账号密码（401）" to AicoDanger
                    } else {
                        message to AicoDanger
                    }
                },
            )
            busy = null
        }
    }

    fun save() {
        if (busy != null) return
        scope.launch {
            busy = "connect"
            note = null
            graph.comfy.setConnection(url, name, username, password).fold(
                onSuccess = {
                    note = "已连接并保存" to AicoSuccess
                },
                onFailure = { error ->
                    note = error.comfyMessage("连接失败") to AicoDanger
                },
            )
            busy = null
        }
    }

    fun connectSaved(server: ComfySavedServer) {
        if (busy != null) return
        showSaved = false
        scope.launch {
            busy = "connect"
            note = null
            graph.comfy.connectSaved(server).fold(
                onSuccess = { note = "已切换到 ${server.name.ifBlank { server.baseUrl }}" to AicoSuccess },
                onFailure = { error -> note = error.comfyMessage("连接失败") to AicoDanger },
            )
            busy = null
        }
    }

    ComfyCard(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("服务器配置", color = AicoText, style = MaterialTheme.typography.titleSmall)
                if (connection != null) {
                    Text(
                        connection!!.baseUrl,
                        color = AicoMuted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                }
            }
            StatusPill(
                if (connection != null) "已连接" else "未连接",
                if (connection != null) AicoSuccess else AicoMuted,
            )
        }

        QuickStartHint(expanded = showGuide, onToggle = { showGuide = !showGuide })
        if (showGuide) {
            QuickStartGuide(onOpenLibrary = onOpenLibrary)
        }

        if (connection != null && !expanded) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AicoContentField)
                    .clickable { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        connection!!.name.ifBlank { "当前服务器" },
                        color = AicoText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        if (connection!!.username.isBlank()) {
                            "未配置账号密码"
                        } else {
                            "账号 ${connection!!.username}"
                        },
                        color = AicoMuted,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    "配置",
                    color = AicoText,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(AicoGlassCardTint)
                        .border(1.dp, AicoGlassBorder, RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        if (expanded) {
            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it
                    if (note?.second == AicoDanger) note = null
                },
                label = { Text("服务器地址") },
                placeholder = { Text("http://192.168.1.10:8188") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = comfyServerFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("名称（可选）") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = comfyServerFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("用户名") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = comfyServerFieldColors(),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("密码") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = comfyServerFieldColors(),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                "只有反向代理启用了 Basic Auth 时才需要账号密码；普通 ComfyUI 留空即可。",
                color = AicoMuted,
                style = MaterialTheme.typography.labelSmall,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComfyCompactPill(
                    text = if (busy == "scan") "查找中…" else "自动查找",
                    enabled = busy == null,
                    onClick = { startScan() },
                )
                Box {
                    ComfyCompactPill(
                        text = if (savedServers.isEmpty()) "已保存服务器" else "已保存 ${savedServers.size}",
                        enabled = savedServers.isNotEmpty(),
                        onClick = { showSaved = true },
                    )
                    DropdownMenu(
                        expanded = showSaved,
                        onDismissRequest = { showSaved = false },
                        shape = ComfyCardShape,
                        containerColor = AicoContentField,
                        tonalElevation = 0.dp,
                        shadowElevation = 10.dp,
                        border = null,
                        modifier = Modifier.widthIn(max = 320.dp),
                    ) {
                        if (savedServers.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("还没有保存的服务器", color = AicoMuted) },
                                onClick = { showSaved = false },
                                enabled = false,
                            )
                        } else {
                            savedServers.forEach { server ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                server.name.ifBlank { server.baseUrl },
                                                color = AicoText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                server.baseUrl,
                                                color = AicoMuted,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { graph.comfy.removeSaved(server) },
                                            modifier = Modifier.size(30.dp),
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "删除已保存服务器",
                                                tint = AicoMuted,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    },
                                    onClick = { connectSaved(server) },
                                )
                            }
                        }
                    }
                }
                if (busy == "scan") {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.CenterVertically).size(16.dp),
                        strokeWidth = 2.dp,
                        color = AicoMuted,
                    )
                }
            }

            if (scanHits.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("发现 ${scanHits.size} 台", color = AicoMuted, style = MaterialTheme.typography.labelSmall)
                    scanHits.forEach { hit ->
                        ComfyCompactPill(
                            text = hit,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                url = hit
                                note = "已填入 $hit，点「测试连接」确认。" to AicoSuccess
                            },
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComfySecondaryButton(
                    text = "测试连接",
                    onClick = { test() },
                    enabled = busy == null,
                    loading = busy == "test",
                    modifier = Modifier.weight(1f),
                )
                ComfyPrimaryButton(
                    text = "保存并连接",
                    onClick = { save() },
                    enabled = busy == null,
                    loading = busy == "connect",
                    loadingText = "连接中…",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        note?.let { (message, color) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AicoContentField)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier
                        .padding(top = 5.dp)
                        .size(6.dp)
                        .background(color, CircleShape),
                )
                Text(
                    message,
                    color = color,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickStartHint(expanded: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = AicoText,
            modifier = Modifier.size(18.dp),
        )
        Text(
            "快速开始",
            color = AicoText,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp),
        )
        Text(
            if (expanded) "收起" else "查看步骤",
            color = AicoMuted,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f).padding(start = 8.dp),
        )
    }
}

@Composable
private fun QuickStartGuide(onOpenLibrary: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AicoContentField)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuickStep(1, "服务器地址", "填写电脑的局域网地址，例如 http://192.168.1.10:8188；也可以点「自动查找」扫描同一 Wi-Fi。")
        QuickStep(2, "测试并保存", "点「测试连接」看到延迟就说明成功；需要账号密码时一并填写，再点「保存并连接」。")
        QuickStep(3, "选工作流", "去工作流库导入 ComfyUI 导出的 API 格式 JSON，回到生成页填写提示词即可。")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            ComfyCompactPill(text = "去工作流库", onClick = onOpenLibrary)
        }
    }
}

@Composable
private fun QuickStep(index: Int, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(AicoText),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                index.toString(),
                color = AicoOnPrimary,
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Column(Modifier.padding(start = 10.dp)) {
            Text(title, color = AicoText, style = MaterialTheme.typography.titleSmall)
            Text(
                body,
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun comfyServerFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
    focusedContainerColor = AicoContentField,
    unfocusedContainerColor = AicoContentField,
    cursorColor = AicoText,
    focusedTextColor = AicoText,
    unfocusedTextColor = AicoText,
    focusedLabelColor = AicoText,
    unfocusedLabelColor = AicoMuted,
    focusedPlaceholderColor = AicoMuted,
    unfocusedPlaceholderColor = AicoMuted,
)
