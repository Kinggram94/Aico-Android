package com.aico.mobile.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aico.mobile.AppGraph
import com.aico.mobile.BuildConfig
import com.aico.mobile.ui.components.AicoCircleIconButton
import com.aico.mobile.ui.components.AicoScreenBackground
import com.aico.mobile.ui.components.AuthorCredits
import com.aico.mobile.ui.components.StatusPill
import com.aico.mobile.ui.components.ThemeModeSelector
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.components.rememberAicoBackdrop
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import com.kyant.backdrop.backdrops.layerBackdrop

@Composable
fun SettingsScreen(
    graph: AppGraph,
    onBack: () -> Unit,
    onSwitchConnection: () -> Unit,
) {
    val active by graph.active.collectAsStateWithLifecycle()
    val session = active ?: return
    val backdrop = rememberAicoBackdrop()
    val shape = RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AicoScreenBackground()
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AicoCircleIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "返回",
                        onClick = onBack,
                        backdrop = backdrop,
                    )
                    Text(
                        "设置",
                        color = AicoText,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        Modifier.fillMaxWidth().glassCard(shape).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                session.connection.name,
                                color = AicoText,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            StatusPill(
                                if (session.connection.mode == "public") "公网" else "局域网",
                                if (session.connection.mode == "public") AicoMuted else AicoSuccess,
                            )
                        }
                        Text(
                            session.connection.baseUrl,
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (session.connection.mode == "lan") {
                            Text(
                                "局域网明文连接，仅在你信任的 Wi-Fi 下使用",
                                color = AicoWarning,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text(
                            "协议 v${session.protocol} · " +
                                if (session.supportsComfy) "ComfyUI 可用" else "仅聊天（请升级电脑端）",
                            color = AicoMuted,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(
                            onClick = onSwitchConnection,
                            modifier = Modifier.padding(top = 4.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AicoGlassBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AicoGlassCardTint,
                                contentColor = AicoText,
                            ),
                        ) {
                            Text("切换连接")
                        }
                    }

                    Column(
                        Modifier.fillMaxWidth().glassCard(shape).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("主题", color = AicoText, style = MaterialTheme.typography.titleSmall)
                        ThemeModeSelector()
                    }

                    Column(
                        Modifier.fillMaxWidth().glassCard(shape).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                    ) {
                        Text("关于", color = AicoText, style = MaterialTheme.typography.titleSmall)
                        AuthorCredits()
                    }

                    Column(
                        Modifier.fillMaxWidth().glassCard(shape).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("手机连接步骤", color = AicoText, style = MaterialTheme.typography.titleSmall)
                        Text("1. 电脑打开 Aico", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                        Text("2. 设置 → 远程访问 → 开启", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                        Text("3. 手机扫码或手动输入地址与配对码", color = AicoMuted, style = MaterialTheme.typography.bodySmall)
                    }

                    Text(
                        "Aico 手机版 ${BuildConfig.VERSION_NAME}",
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }
}
