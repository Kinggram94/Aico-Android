package com.aico.mobile.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aico.mobile.data.api.AicoClient
import com.aico.mobile.data.api.ApiException
import com.aico.mobile.data.api.UnauthorizedException
import com.aico.mobile.data.dto.Skill
import com.aico.mobile.ui.components.AicoCenterDialog
import com.aico.mobile.ui.components.glassCard
import com.aico.mobile.ui.theme.AicoContentBorder
import com.aico.mobile.ui.theme.AicoContentField
import com.aico.mobile.ui.theme.AicoGlassCardTint
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoOnPrimary
import com.aico.mobile.ui.theme.AicoText
import com.aico.mobile.util.ErrorMessages
import kotlinx.coroutines.CancellationException

@Composable
fun SkillPickerSheet(
    client: AicoClient,
    selectedIds: Set<String>,
    onToggle: (Skill) -> Unit,
    onDismiss: () -> Unit,
) {
    var skills by remember { mutableStateOf<List<Skill>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        skills = null
        error = null
        try {
            skills = client.skills()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (exception: Exception) {
            error = when (exception) {
                is ApiException -> if (exception.status == 404) {
                    "桌面端版本不支持技能列表，请把电脑端 Aico 更新到 1.4.5 以上。"
                } else {
                    ErrorMessages.messageFor(exception)
                }
                is UnauthorizedException -> ErrorMessages.EXPIRED
                else -> ErrorMessages.messageFor(exception)
            }
        }
    }

    val filtered = skills.orEmpty().filter { skill ->
        query.isBlank() || listOf(
            skill.name,
            skill.description,
            skill.model,
            skill.category,
            skill.tags.joinToString(" "),
        ).any { it.contains(query.trim(), ignoreCase = true) }
    }

    AicoCenterDialog(
        onDismissRequest = onDismiss,
        title = "使用 Skill",
        subtitle = "只显示电脑端技能页已开启的技能；选中的技能随下一条消息发送。",
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("搜索技能", color = AicoMuted) },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AicoContentBorder,
                unfocusedBorderColor = AicoContentBorder,
                focusedContainerColor = AicoContentField,
                unfocusedContainerColor = AicoContentField,
                cursorColor = AicoText,
                focusedTextColor = AicoText,
                unfocusedTextColor = AicoText,
                focusedPlaceholderColor = AicoMuted,
                unfocusedPlaceholderColor = AicoMuted,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        when {
            error != null -> {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        error.orEmpty(),
                        color = AicoMuted,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                    )
                    TextButton(onClick = { reload += 1 }) {
                        Text("重试", color = AicoText)
                    }
                }
            }
            skills == null -> {
                Box(
                    Modifier.fillMaxWidth().height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AicoText, strokeWidth = 2.dp)
                }
            }
            filtered.isEmpty() -> {
                Text(
                    if (skills.orEmpty().isEmpty()) {
                        "电脑端还没有开启技能，请先在电脑端技能页打开开关。"
                    } else {
                        "没有匹配的技能。"
                    },
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    textAlign = TextAlign.Center,
                )
            }
            else -> {
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(filtered, key = { it.id }) { skill ->
                        SkillRow(
                            skill = skill,
                            selected = skill.id in selectedIds,
                            onClick = { onToggle(skill) },
                        )
                    }
                }
            }
        }
        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(46.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AicoText,
                contentColor = AicoOnPrimary,
            ),
        ) {
            Text("完成")
        }
    }
}

@Composable
private fun SkillRow(
    skill: Skill,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .glassCard(shape)
            .then(
                if (selected) {
                    Modifier.border(1.dp, AicoText.copy(alpha = 0.24f), shape)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(AicoGlassCardTint),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.AutoFixHigh,
                contentDescription = null,
                tint = AicoText,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                skill.name,
                color = AicoText,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = listOfNotNull(
                skill.model.takeIf { it.isNotBlank() },
                skill.category.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    color = AicoMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (skill.description.isNotBlank()) {
                Text(
                    skill.description,
                    color = AicoMuted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
        }
        Checkbox(
            checked = selected,
            onCheckedChange = { onClick() },
            colors = CheckboxDefaults.colors(
                checkedColor = AicoText,
                uncheckedColor = AicoMuted,
                checkmarkColor = AicoOnPrimary,
            ),
        )
    }
}

@Composable
fun SelectedSkillsRow(
    skills: List<Skill>,
    onRemove: (Skill) -> Unit,
) {
    if (skills.isEmpty()) return
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        skills.forEach { skill ->
            val shape = RoundedCornerShape(999.dp)
            Row(
                Modifier
                    .glassCard(shape)
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    skill.name,
                    color = AicoText,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 140.dp),
                )
                Box(
                    Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .clickable { onRemove(skill) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "移除 ${skill.name}",
                        tint = AicoMuted,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
