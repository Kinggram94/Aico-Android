package com.aico.mobile.ui.comfyui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aico.mobile.AppGraph
import com.aico.mobile.data.comfyui.ComfyUiClient
import com.aico.mobile.data.comfyui.ComfyUrls
import com.aico.mobile.ui.scan.ScanScreen
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoRadiusField
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.util.PairQrParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * First-run / disconnected screen for direct mode.
 *
 * Connectivity is always proven against `/system_stats`, the same check the
 * repository performs, so "测试连接" and "连接" cannot disagree.
 */
@Composable
fun ComfyConnectScreen(graph: AppGraph) {
    val scope = rememberCoroutineScope()
    var url by rememberSaveable { mutableStateOf(DEFAULT_COMFY_URL) }
    var scanning by remember { mutableStateOf(false) }
    var working by remember { mutableStateOf<String?>(null) }
    var attempted by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Pair<String, Color>?>(null) }
    val normalized = ComfyUrls.normalize(url)
    val invalidAddress = attempted && normalized == null

    suspend fun probe(): Result<Unit> = try {
        val target = normalized ?: error("请输入完整地址，例如 http://192.168.1.10:8188")
        ComfyUiClient(target).systemStats()
        Result.success(Unit)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        Result.failure(error)
    }

    fun test() {
        if (working != null) return
        attempted = true
        if (ComfyUrls.normalize(url) == null) {
            status = "请输入完整地址，例如 http://192.168.1.10:8188" to AicoDanger
            return
        }
        scope.launch {
            working = "test"
            status = null
            val result = probe()
            status = result.fold(
                onSuccess = { "连接成功，ComfyUI 可用" to AicoSuccess },
                onFailure = { it.comfyMessage("无法连接 ComfyUI") to AicoDanger },
            )
            working = null
        }
    }

    fun connect(target: String = url) {
        if (working != null) return
        attempted = true
        scope.launch {
            working = "connect"
            status = null
            val result = graph.comfy.setConnection(target)
            status = result.fold(
                onSuccess = { "已连接" to AicoSuccess },
                onFailure = { it.comfyMessage("连接失败，请检查地址") to AicoDanger },
            )
            working = null
        }
    }

    fun useScannedCode(raw: String): Boolean {
        scanning = false
        val payload = PairQrParser.parse(raw)
        if (payload == null) {
            status = "不是 Aico 配对二维码" to AicoDanger
            return true
        }
        val target = payload.comfyUrl?.let { ComfyUrls.normalize(it) }
            ?: ComfyUrls.fromAicoPairing(payload.baseUrl)
        if (target == null) {
            status = "二维码未包含 ComfyUI 地址；局域网码请确认电脑与手机同一 Wi-Fi，公网码请更新桌面端 Aico 后重新开启隧道" to AicoDanger
            return true
        }
        url = target
        connect(target)
        return true
    }

    if (scanning) {
        ScanScreen(
            onResult = { useScannedCode(it) },
            onClose = { scanning = false },
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = ComfyContentPadding, end = ComfyContentPadding, top = comfyTopInset(), bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 18.dp)) {
            Icon(
                Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = AicoText,
                modifier = Modifier.size(34.dp),
            )
            Text(
                "连接 ComfyUI",
                color = AicoText,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                "直连电脑上的 ComfyUI，用自己的 API 工作流出图。",
                color = AicoMuted,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        ComfyCard(
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("连接地址", color = AicoText, style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it
                    if (status?.second == AicoDanger) status = null
                },
                singleLine = true,
                label = { Text("地址") },
                placeholder = { Text(DEFAULT_COMFY_URL) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                isError = invalidAddress,
                supportingText = if (invalidAddress) {
                    {
                        Text(
                            "请输入完整地址，例如 http://192.168.1.10:8188",
                            color = AicoDanger,
                        )
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(AicoRadiusField),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AicoText,
                    unfocusedBorderColor = AicoContentBorder,
                    errorBorderColor = AicoDanger,
                    focusedContainerColor = AicoContentField,
                    unfocusedContainerColor = AicoContentField,
                    errorContainerColor = AicoContentField,
                    cursorColor = AicoText,
                    focusedLabelColor = AicoText,
                    unfocusedLabelColor = AicoMuted,
                    errorLabelColor = AicoDanger,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            ComfySecondaryButton(
                text = "扫 Aico 远程码连接",
                onClick = { scanning = true },
                enabled = working == null,
                icon = Icons.Outlined.QrCodeScanner,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ComfySecondaryButton(
                    text = "测试连接",
                    onClick = { test() },
                    enabled = working == null,
                    loading = working == "test",
                    modifier = Modifier.weight(1f),
                )
                ComfyPrimaryButton(
                    text = "连接",
                    onClick = { connect() },
                    enabled = working == null,
                    loading = working == "connect",
                    loadingText = "连接中…",
                    modifier = Modifier.weight(1f),
                )
            }
            status?.let { (message, color) ->
                Text(
                    message,
                    color = color,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        ComfyCard(
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Text("怎么连接", color = AicoText, style = MaterialTheme.typography.titleSmall)
            HintLine("电脑打开 Aico → 画布 → 允许局域网访问")
            HintLine("扫 Aico 局域网二维码会使用同一 IP 的 8188 端口")
            HintLine("也可以直接启动 ComfyUI，保持手机和电脑在同一 Wi-Fi")
            HintLine("地址格式：http://局域网IP:8188")
            Text(
                "ComfyUI 没有登录鉴权，请只在自己信任的局域网中使用。",
                color = AicoDanger,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Text(
            "直连模式与 Aico 会话互不影响；切回 Aico 模式不会断开这里的连接。",
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun HintLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            "·",
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(end = 6.dp),
        )
        Text(text, color = AicoMuted, style = MaterialTheme.typography.bodySmall)
    }
}
