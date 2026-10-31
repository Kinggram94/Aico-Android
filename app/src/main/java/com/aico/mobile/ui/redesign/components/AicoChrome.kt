package com.aico.mobile.ui.redesign.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.redesign.AicoComposerShape
import com.aico.mobile.ui.redesign.AicoSpacing
import com.aico.mobile.ui.redesign.LocalAicoColors
import com.kyant.backdrop.Backdrop

@Composable
fun DrawerGlyphButton(
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(AicoSpacing.touchTarget),
        contentAlignment = Alignment.Center,
    ) {
        AicoGlassCapsule(
            backdrop = backdrop,
            shape = CircleShape,
            modifier = Modifier
                .size(46.dp)
                .clickable(onClick = onClick),
        ) {
            Column(
                Modifier.size(46.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .width(21.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(LocalAicoColors.current.text),
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .width(14.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(LocalAicoColors.current.text),
                )
            }
        }
    }
}

@Composable
fun MessageTopBar(
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    onNewChat: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(AicoSpacing.topBarHeight)
            .padding(horizontal = AicoSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        DrawerGlyphButton(backdrop, onMenu)
        AicoGlassGroup(
            backdrop = backdrop,
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            TopAction(
                icon = Icons.Outlined.Edit,
                contentDescription = "新建聊天",
                onClick = onNewChat,
            )
            TopAction(
                icon = Icons.Outlined.MoreHoriz,
                contentDescription = "聊天选项",
                onClick = onMore,
            )
        }
    }
}

@Composable
fun PageTopBar(
    title: String,
    backdrop: Backdrop?,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    actionIcon: ImageVector? = null,
    actionDescription: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(AicoSpacing.topBarHeight)
            .padding(horizontal = AicoSpacing.screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerGlyphButton(backdrop, onMenu)
        Text(
            title,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 14.dp),
            color = LocalAicoColors.current.text,
            fontSize = 17.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        if (actionIcon != null && onAction != null) {
            AicoGlassCircle(
                icon = actionIcon,
                contentDescription = actionDescription.orEmpty(),
                onClick = onAction,
                backdrop = backdrop,
            )
        } else {
            Spacer(Modifier.size(AicoSpacing.touchTarget))
        }
    }
}

@Composable
private fun TopAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .width(41.dp)
            .height(42.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = LocalAicoColors.current.text,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun AicoComposer(
    backdrop: Backdrop?,
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "问问 Aico",
    onAdd: (() -> Unit)? = null,
    canSendOverride: Boolean? = null,
) {
    val colors = LocalAicoColors.current
    val focusRequester = remember { FocusRequester() }
    val canSend = canSendOverride ?: value.isNotBlank()

    AicoGlassCapsule(
        backdrop = backdrop,
        shape = AicoComposerShape,
        modifier = modifier
            .fillMaxWidth()
            .imePadding(),
        tint = colors.surface.copy(alpha = if (backdrop == null) 0.96f else 0.38f),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Outlined.Add,
                contentDescription = "添加附件",
                tint = colors.text,
                modifier = Modifier
                    .padding(bottom = 9.dp)
                    .size(24.dp)
                    .let { modifier ->
                        if (onAdd != null) {
                            modifier.clickable(onClick = onAdd)
                        } else {
                            modifier
                        }
                    },
            )
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp, max = 128.dp)
                    .padding(vertical = 5.dp),
            ) {
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = colors.secondary,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    textStyle = TextStyle(
                        color = colors.text,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    keyboardActions = KeyboardActions(),
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (canSend) colors.accent else colors.raised)
                    .clickable(enabled = canSend, onClick = onSend),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.ArrowUpward,
                    contentDescription = "发送",
                    tint = if (canSend) colors.text else colors.secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun AicoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
    )
}

data class AicoRowAction(
    val icon: ImageVector? = null,
    val title: String,
    val supporting: String? = null,
    val trailing: String? = null,
    val onClick: () -> Unit,
)

@Composable
fun AicoSettingsRow(
    action: AicoRowAction,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAicoColors.current
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = action.onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        action.icon?.let {
            Icon(it, null, tint = colors.text, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(action.title, color = colors.text, fontSize = 15.sp)
            action.supporting?.let {
                Text(it, color = colors.secondary, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
        action.trailing?.let {
            Text(it, color = colors.secondary, fontSize = 13.sp)
        }
    }
}

@Composable
fun SectionDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LocalAicoColors.current.line),
    )
}

@Composable
fun EmptyAlphaSpacer(height: Int, modifier: Modifier = Modifier) {
    Spacer(modifier.height(height.dp))
}

@Composable
fun MutedLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        color = LocalAicoColors.current.secondary,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )
}
