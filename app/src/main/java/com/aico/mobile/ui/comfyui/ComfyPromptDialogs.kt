package com.aico.mobile.ui.comfyui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aico.mobile.ui.components.AicoCenterDialog
import com.aico.mobile.ui.theme.AicoBackground
import com.aico.mobile.ui.theme.AicoButtonTokens
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoDanger
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText

@Composable
internal fun ComfyPromptDraftDialog(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    initial: String = "",
) {
    var draft by remember { mutableStateOf(initial) }
    AicoCenterDialog(
        onDismissRequest = onDismiss,
        title = title,
        subtitle = subtitle,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            minLines = 4,
            maxLines = 8,
            placeholder = { Text("写下常用的提示词…", color = AicoMuted) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = AicoContentField,
                unfocusedContainerColor = AicoContentField,
                cursorColor = AicoText,
                focusedTextColor = AicoText,
                unfocusedTextColor = AicoText,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(AicoButtonTokens.ActionGap),
        ) {
            ComfySecondaryButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            DialogPill(
                label = "保存",
                enabled = draft.isNotBlank() && draft.trim() != initial.trim(),
                onClick = { onSave(draft) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun ComfyPromptDeleteDialog(
    text: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AicoCenterDialog(
        onDismissRequest = onDismiss,
        title = "删除提示词",
        subtitle = "只会移除手机里的这一条，不影响其他提示词。",
    ) {
        Text(
            text,
            color = AicoMuted,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(AicoButtonTokens.ActionGap),
        ) {
            ComfySecondaryButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(AicoButtonTokens.DialogActionHeight)
                    .clip(RoundedCornerShape(999.dp))
                    .background(AicoDanger.copy(alpha = 0.12f))
                    .border(1.dp, AicoDanger.copy(alpha = 0.32f), RoundedCornerShape(999.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "删除",
                    color = AicoDanger,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun DialogPill(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .height(AicoButtonTokens.DialogActionHeight)
            .clip(RoundedCornerShape(999.dp))
            .background(if (enabled) AicoText else AicoGlassCardTint)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (enabled) AicoBackground else AicoMuted,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
