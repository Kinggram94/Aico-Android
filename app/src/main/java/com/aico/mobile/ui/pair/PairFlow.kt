package com.aico.mobile.ui.pair

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.data.store.SavedConnection
import com.aico.mobile.ui.components.AicoGlassBackground
import com.aico.mobile.ui.components.ErrorDialog
import com.aico.mobile.ui.components.LoadingOverlay
import com.aico.mobile.ui.components.StatusPill
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.scan.ScanScreen
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.aico.mobile.util.PairQrParser
import kotlinx.coroutines.launch

private enum class PairMode { Connections, Scan, Manual }

@Composable
fun PairFlow(
    graph: AppGraph,
    onConnected: () -> Unit,
    onSwitchMode: () -> Unit = {},
) {
    var mode by rememberSaveable { mutableStateOf(PairMode.Scan) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun pair(baseUrl: String, token: String, name: String?, comfyUrl: String? = null) {
        scope.launch {
            busy = true
            error = null
            graph.pair(baseUrl, token, name, comfyUrl)
                .onSuccess { onConnected() }
                .onFailure { error = it.message ?: "配对失败" }
            busy = false
        }
    }

    when (mode) {
        PairMode.Scan -> ScanScreen(
            onResult = { raw ->
                val payload = PairQrParser.parse(raw)
                if (payload == null) {
                    error = "不是 Aico 配对二维码"
                    false
                } else {
                    mode = PairMode.Connections
                    pair(payload.baseUrl, payload.token, payload.name, payload.comfyUrl)
                    true
                }
            },
            onClose = { mode = PairMode.Connections },
        )
        PairMode.Manual -> ManualPairScreen(
            onBack = { mode = PairMode.Connections },
            onPair = { base, code -> pair(base, code, null) },
        )
        PairMode.Connections -> ConnectionsScreen(
            graph = graph,
            onScan = { mode = PairMode.Scan },
            onManual = { mode = PairMode.Manual },
            onError = { error = it },
            onSwitchMode = onSwitchMode,
        )
    }

    if (busy) LoadingOverlay("正在连接…")
    error?.let { ErrorDialog(message = it, onDismiss = { error = null }) }
}

@Composable
private fun ManualPairScreen(onBack: () -> Unit, onPair: (String, String) -> Unit) {
    var address by rememberSaveable { mutableStateOf("192.168.1.10:4318") }
    var code by rememberSaveable { mutableStateOf("") }
    Box(Modifier.fillMaxSize()) {
        AicoGlassBackground()
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("手动连接", color = AicoText, style = MaterialTheme.typography.headlineSmall)
            Text("输入电脑端显示的地址和 8 位配对码", color = AicoMuted)
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("地址") },
                placeholder = { Text("192.168.1.10:4318") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = pairFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = code,
                onValueChange = { code = it.uppercase().take(8) },
                label = { Text("配对码") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                shape = RoundedCornerShape(14.dp),
                colors = pairFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { onPair(address, code) },
                enabled = address.isNotBlank() && code.length == 8,
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("连接") }
            TextButton(onClick = onBack) { Text("返回", color = AicoMuted) }
        }
    }
}

@Composable
private fun pairFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AicoText,
    unfocusedBorderColor = AicoContentBorder,
    focusedContainerColor = AicoContentField,
    unfocusedContainerColor = AicoContentField,
    cursorColor = AicoText,
    focusedTextColor = AicoText,
    unfocusedTextColor = AicoText,
    focusedLabelColor = AicoText,
    unfocusedLabelColor = AicoMuted,
)

@Composable
private fun ConnectionsScreen(
    graph: AppGraph,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onError: (String) -> Unit,
    onSwitchMode: () -> Unit,
) {
    val connections by graph.connections.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize()) {
        AicoGlassBackground()
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("连接 Aico", color = AicoText, style = MaterialTheme.typography.headlineMedium)
            Text("手机与电脑在同一网络即可；出门时可使用公网隧道二维码", color = AicoMuted)
            Button(onClick = onScan, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Outlined.QrCodeScanner, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("扫码连接")
            }
            TextButton(onClick = onManual) { Text("手动输入地址和配对码", color = AicoMuted) }

            if (connections.isNotEmpty()) {
                Text("最近连接", color = AicoMuted, style = MaterialTheme.typography.labelLarge)
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(connections, key = { it.id }) { item ->
                        ConnectionRow(
                            item = item,
                            onSelect = {
                                scope.launch {
                                    graph.select(item.id).onFailure { onError(it.message ?: "连接失败") }
                                }
                            },
                            onDelete = { scope.launch { graph.remove(item.id) } },
                        )
                    }
                }
            }
            if (connections.isEmpty()) {
                Spacer(Modifier.weight(1f))
            }
            Text(
                "电脑端：设置 → 远程访问 → 开启 → 用手机扫码",
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = onSwitchMode, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("直接使用 Comfy 模式", color = AicoMuted)
            }
        }
    }
}

@Composable
private fun ConnectionRow(item: SavedConnection, onSelect: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .glassCard(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.name, color = AicoText, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = if (item.mode == "public") "公网" else "局域网",
                    color = if (item.mode == "public") AicoWarning else AicoSuccess,
                )
            }
            Text(item.baseUrl, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, contentDescription = "删除", tint = AicoMuted)
        }
    }
}
