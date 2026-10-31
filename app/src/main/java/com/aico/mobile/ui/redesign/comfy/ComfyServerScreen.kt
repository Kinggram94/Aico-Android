package com.aico.mobile.ui.redesign.comfy

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoFieldShape
import com.aico.mobile.ui.redesign.AicoPillShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.aico.mobile.ui.redesign.components.PageTopBar
import com.aico.mobile.ui.redesign.components.SectionDivider
import com.kyant.backdrop.Backdrop

@Composable
fun ComfyServerScreen(
    backdrop: Backdrop?,
    connectionName: String,
    connectionUrl: String,
    connected: Boolean,
    savedServers: List<com.aico.mobile.data.comfyui.ComfySavedServer>,
    discovered: List<String>,
    scanning: Boolean,
    notice: String?,
    onMenu: () -> Unit,
    onTest: (String, String, String) -> Unit,
    onConnect: (String, String?, String, String) -> Unit,
    onConnectSaved: (com.aico.mobile.data.comfyui.ComfySavedServer) -> Unit,
    onRemoveSaved: (com.aico.mobile.data.comfyui.ComfySavedServer) -> Unit,
    onScan: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    var url by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(
        modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
    ) {
        PageTopBar(
            title = "服务器",
            backdrop = backdrop,
            onMenu = onMenu,
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AicoSpacing.screen),
        ) {
            if (connectionUrl.isNotBlank()) {
                Text(
                    "当前服务器",
                    modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
                    color = colors.secondary,
                    fontSize = 12.sp,
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(
                                if (connected) colors.success else colors.secondary,
                                CircleShape,
                            ),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            connectionName.ifBlank { "ComfyUI" },
                            color = colors.text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(connectionUrl, color = colors.secondary, fontSize = 12.sp)
                    }
                    Text(
                        if (connected) "已连接" else "未连接",
                        color = colors.secondary,
                        fontSize = 12.sp,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("测试连接") { onTest(connectionUrl, "", "") }
                    SecondaryButton("断开") { onDisconnect() }
                }
                SectionDivider(Modifier.padding(vertical = 16.dp))
            }

            Text(
                "添加服务器",
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                color = colors.secondary,
                fontSize = 12.sp,
            )
            LabeledField("地址", "http://192.168.1.26:8188", url) { url = it }
            LabeledField("名称（可选）", "工作台 PC", name) { name = it }
            LabeledField("用户名（可选）", "", username) { username = it }
            LabeledField("密码（可选）", "", password) { password = it }
            Row(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton("测试") { onTest(url, username, password) }
                PrimaryButton("保存并连接", enabled = url.isNotBlank()) {
                    onConnect(url, name.takeIf { it.isNotBlank() }, username, password)
                }
            }

            SectionDivider(Modifier.padding(vertical = 18.dp))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "局域网发现",
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        if (scanning) "正在扫描当前网络…" else "查找同网段开放的 8188 端口",
                        color = colors.secondary,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    if (scanning) "扫描中" else "开始扫描",
                    modifier = Modifier
                        .clip(AicoPillShape)
                        .background(if (scanning) colors.raised else colors.accent)
                        .clickable(enabled = !scanning, onClick = onScan)
                        .padding(horizontal = 15.dp, vertical = 9.dp),
                    color = if (scanning) colors.secondary else Color.White,
                    fontSize = 12.sp,
                )
            }
            discovered.forEach { server ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clickable {
                            onConnect(server, "ComfyUI", "", "")
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Outlined.Wifi,
                        null,
                        tint = colors.text,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(server, color = colors.text, fontSize = 14.sp)
                        Text("点击连接", color = colors.secondary, fontSize = 12.sp)
                    }
                }
                SectionDivider()
            }

            if (savedServers.isNotEmpty()) {
                Text(
                    "已保存服务器",
                    modifier = Modifier.padding(top = 18.dp, bottom = 4.dp),
                    color = colors.secondary,
                    fontSize = 12.sp,
                )
                savedServers.forEach { server ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clickable { onConnectSaved(server) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Dns,
                            null,
                            tint = colors.text,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                server.name.ifBlank { "ComfyUI" },
                                color = colors.text,
                                fontSize = 14.sp,
                            )
                            Text(server.baseUrl, color = colors.secondary, fontSize = 12.sp)
                        }
                        Text(
                            "删除",
                            modifier = Modifier
                                .clickable { onRemoveSaved(server) }
                                .padding(8.dp),
                            color = colors.secondary,
                            fontSize = 12.sp,
                        )
                    }
                    SectionDivider()
                }
            }

            notice?.let {
                Text(
                    it,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 20.dp),
                    color = colors.secondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(label, color = colors.secondary, fontSize = 12.sp, modifier = Modifier.padding(top = 9.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(AicoFieldShape)
            .background(colors.field)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(placeholder, color = colors.secondary, fontSize = 13.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
        )
    }
}

@Composable
private fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = Modifier
            .clip(AicoPillShape)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        color = colors.text,
        fontSize = 13.sp,
    )
}

@Composable
private fun PrimaryButton(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = LocalAicoColors.current
    Text(
        label,
        modifier = Modifier
            .clip(AicoPillShape)
            .background(if (enabled) colors.accent else colors.raised)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        color = if (enabled) Color.White else colors.secondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}
