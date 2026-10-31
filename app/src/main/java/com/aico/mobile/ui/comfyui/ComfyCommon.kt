package com.aico.mobile.ui.comfyui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aico.mobile.data.comfyui.ComfyJobStatus
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentCard
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.theme.AicoCardPadding
import com.aico.mobile.ui.theme.AicoControlHeight
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassBorder
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoGlassSheetTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoRadiusField
import com.aico.mobile.ui.theme.AicoRadiusPanel
import com.aico.mobile.ui.theme.AicoShapePill
import com.aico.mobile.ui.theme.AicoSuccess
import com.aico.mobile.ui.theme.AicoSurface
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.ui.theme.AicoWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal const val DEFAULT_COMFY_URL = "http://192.168.1.10:8188"

/** iOS-style grouped surface: flat #1C1C1E card, no glowing rim. */
internal val ComfyCardShape = RoundedCornerShape(14.dp)
internal val ComfyFieldShape = RoundedCornerShape(10.dp)

internal fun Modifier.comfySurface(
    shape: androidx.compose.ui.graphics.Shape = ComfyCardShape,
    color: Color = AicoContentCard,
): Modifier = clip(shape).background(color, shape)

internal fun Modifier.comfyField(
    shape: androidx.compose.ui.graphics.Shape = ComfyFieldShape,
    color: Color = AicoContentField,
): Modifier = clip(shape).background(color, shape)

internal data class PickedFile(
    val bytes: ByteArray,
    val mime: String,
    val name: String,
)

internal fun Throwable.comfyMessage(fallback: String = "操作失败"): String =
    message?.trim()?.takeIf { it.isNotEmpty() } ?: fallback

internal fun ComfyJobStatus.label(): String = when (this) {
    ComfyJobStatus.LocalQueued -> "本地排队"
    ComfyJobStatus.Queued -> "排队中"
    ComfyJobStatus.Running -> "生成中"
    ComfyJobStatus.Done -> "已完成"
    ComfyJobStatus.Error -> "失败"
    ComfyJobStatus.Cancelled -> "已取消"
}

internal fun ComfyJobStatus.color(): Color = when (this) {
    ComfyJobStatus.LocalQueued -> AicoMuted
    ComfyJobStatus.Queued -> AicoWarning
    ComfyJobStatus.Running -> AicoWarning
    ComfyJobStatus.Done -> AicoSuccess
    ComfyJobStatus.Error -> AicoDanger
    ComfyJobStatus.Cancelled -> AicoMuted
}

internal suspend fun readPickedFile(context: Context, uri: Uri): PickedFile =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val name = resolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?: "file"
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法读取文件")
        PickedFile(bytes, mime, name)
    }

internal fun formatComfyTime(ms: Long): String {
    if (ms <= 0) return ""
    return SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date(ms))
}

@Composable
internal fun ComfyPageTitle(title: String, subtitle: String? = null) {
    Column(Modifier.fillMaxWidth().padding(bottom = 2.dp)) {
        Text(
            title,
            color = AicoText,
            style = MaterialTheme.typography.headlineSmall,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                subtitle,
                color = AicoMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

@Composable
internal fun ComfyCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(AicoCardPadding),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && pressed) 0.985f else 1f,
        animationSpec = tween(120),
        label = "card-press",
    )
    Column(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .comfySurface(ComfyCardShape)
            .then(
                if (selected) {
                    Modifier.border(1.dp, AicoContentBorder, ComfyCardShape)
                } else {
                    Modifier
                },
            )
            .then(
                if (onClick != null) {
                    Modifier
                        .hoverable(interaction)
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            onClick = onClick,
                        )
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

@Composable
internal fun ComfyPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String = text,
    icon: ImageVector? = null,
) {
    Button(
        onClick = { if (!loading) onClick() },
        enabled = enabled || loading,
        modifier = modifier.heightIn(min = AicoControlHeight),
        shape = AicoShapePill,
        colors = ButtonDefaults.buttonColors(
            containerColor = AicoText,
            contentColor = AicoOnPrimary,
            disabledContainerColor = AicoGlassCardTint,
            disabledContentColor = AicoMuted,
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AicoOnPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(loadingText, style = MaterialTheme.typography.labelLarge)
        } else {
            icon?.let {
                Icon(it, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun ComfySecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = { if (!loading) onClick() },
        enabled = enabled || loading,
        modifier = modifier.heightIn(min = AicoButtonTokens.SecondaryHeight),
        shape = AicoShapePill,
        border = null,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = AicoContentField,
            contentColor = AicoText,
            disabledContentColor = AicoMuted,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = AicoText,
            )
        } else {
            icon?.let {
                Icon(it, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun ComfyDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    TextButton(
        onClick = { if (!loading) onClick() },
        enabled = enabled || loading,
        modifier = modifier.heightIn(min = 44.dp),
    ) {
        Text(
            if (loading) "处理中…" else text,
            color = AicoDanger,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

/** Small glass capsule for secondary actions inside card headers. */
@Composable
internal fun ComfyCompactPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
) {
    Row(
        modifier
            .heightIn(min = 34.dp)
            .clip(AicoShapePill)
            .background(if (selected) AicoText else AicoGlassCardTint)
            .border(1.dp, if (selected) AicoText else AicoGlassBorder, AicoShapePill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = if (selected) AicoOnPrimary else if (enabled) AicoText else AicoMuted,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
internal fun ComfyNote(text: String) {
    Text(
        text,
        color = AicoMuted,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .fillMaxWidth()
            .comfySurface(RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

@Composable
internal fun StatusPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(color.copy(alpha = 0.10f), AicoShapePill)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun ComfyEmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .comfySurface(RoundedCornerShape(28.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(AicoGlassCardTint)
                    .border(1.dp, AicoGlassBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = AicoText, modifier = Modifier.size(27.dp))
            }
            Text(
                title,
                color = AicoText,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 18.dp),
            )
            Text(
                message,
                color = AicoMuted,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (primaryLabel != null && onPrimary != null) {
                ComfyPrimaryButton(
                    text = primaryLabel,
                    onClick = onPrimary,
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp),
                )
            }
            if (secondaryLabel != null && onSecondary != null) {
                ComfySecondaryButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
internal fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = AicoText,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier,
    )
}

/**
 * Light-theme dropdown used for model/VAE choices. Deliberately built from a
 * dropdown menu over a bordered row so it matches the Aico light surfaces.
 */
@Composable
internal fun ComfySelect(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "选择",
    enabled: Boolean = true,
    loading: Boolean = false,
    emptyText: String = "没有可用选项",
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier) {
        if (label != null) {
            FieldLabel(label)
            Spacer(Modifier.height(6.dp))
        }
        Box(Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .comfyField(RoundedCornerShape(AicoRadiusField))
                    .clickable(enabled = enabled && !loading) { expanded = true }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = value.ifBlank { if (loading) "加载中…" else placeholder },
                    color = if (value.isBlank()) AicoMuted else AicoText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = AicoMuted,
                    )
                } else {
                    Icon(
                        Icons.Outlined.ExpandMore,
                        contentDescription = label?.let { "展开$it" } ?: "展开选项",
                        tint = if (enabled) AicoMuted else AicoBorder,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = ComfyCardShape,
                containerColor = AicoContentField,
                tonalElevation = 0.dp,
                shadowElevation = 10.dp,
                border = null,
            ) {
                if (options.isEmpty()) {
                    DropdownMenuItem(
                        text = { Text(emptyText, color = AicoMuted) },
                        onClick = { expanded = false },
                        enabled = false,
                    )
                } else {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    option,
                                    color = if (option == value) AicoText else AicoMuted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                expanded = false
                                if (option != value) onValueChange(option)
                            },
                        )
                    }
                }
            }
        }
    }
}
