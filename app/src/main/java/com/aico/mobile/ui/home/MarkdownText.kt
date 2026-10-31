package com.aico.mobile.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aico.mobile.ui.theme.AicoBorder
import com.aico.mobile.ui.theme.AicoCard
import com.aico.mobile.ui.theme.AicoMuted
import com.aico.mobile.ui.theme.AicoText

/**
 * Lightweight, dependency-free markdown renderer for assistant messages.
 *
 * Supported: #/##/### headings, unordered (-, *, +) and ordered lists, bold **,
 * italic *, inline `code`, fenced code blocks, blockquotes and paragraphs.
 * Body text stays selectable.
 */
@Composable
fun MarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
    color: Color = AicoText,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    if (blocks.isEmpty()) return
    SelectionContainer {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            blocks.forEach { block ->
                when (block) {
                    is MarkdownBlock.Heading -> {
                        val (size, lineHeight) = when (block.level) {
                            1 -> 24.sp to 31.sp
                            2 -> 20.sp to 27.sp
                            else -> 17.sp to 24.sp
                        }
                        Text(
                            text = inline(block.text),
                            color = color,
                            style = style.copy(
                                fontSize = size,
                                lineHeight = lineHeight,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            modifier = Modifier.padding(
                                top = if (block.level == 1) 6.dp else 4.dp,
                            ),
                        )
                    }

                    is MarkdownBlock.Paragraph -> {
                        Text(text = inline(block.text), color = color, style = style)
                    }

                    is MarkdownBlock.Bullets -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            block.items.forEach { item ->
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "•",
                                        color = color,
                                        style = style,
                                        modifier = Modifier.padding(end = 10.dp),
                                    )
                                    Text(
                                        text = inline(item),
                                        color = color,
                                        style = style,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    is MarkdownBlock.Numbered -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            block.items.forEach { (number, item) ->
                                Row(Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "$number.",
                                        color = color,
                                        style = style.copy(fontWeight = FontWeight.Medium),
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                    Text(
                                        text = inline(item),
                                        color = color,
                                        style = style,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    is MarkdownBlock.Code -> {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(AicoCard, RoundedCornerShape(14.dp))
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = block.code,
                                color = AicoText,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                ),
                            )
                        }
                    }

                    is MarkdownBlock.Quote -> {
                        Row(Modifier.height(IntrinsicSize.Min)) {
                            Box(
                                Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(AicoBorder, RoundedCornerShape(2.dp)),
                            )
                            Text(
                                text = inline(block.text),
                                color = AicoMuted,
                                style = style,
                                modifier = Modifier.padding(start = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class Bullets(val items: List<String>) : MarkdownBlock
    data class Numbered(val items: List<Pair<String, String>>) : MarkdownBlock
    data class Code(val code: String) : MarkdownBlock
    data class Quote(val text: String) : MarkdownBlock
}

private val headingRegex = Regex("^(#{1,6})\\s+(.+)$")
private val bulletRegex = Regex("^\\s*[-*+]\\s+(.+)$")
private val numberedRegex = Regex("^\\s*(\\d+)[.)]\\s+(.+)$")
private val quoteRegex = Regex("^\\s*>\\s?(.*)$")

private fun isBlockStart(line: String): Boolean {
    val trimmed = line.trim()
    return trimmed.startsWith("```") ||
        headingRegex.matches(trimmed) ||
        bulletRegex.matches(line) ||
        numberedRegex.matches(line) ||
        quoteRegex.matches(line)
}

private fun parseMarkdown(source: String): List<MarkdownBlock> {
    val normalized = source.replace("\r\n", "\n").replace('\r', '\n')
    val lines = normalized.split('\n')
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0

    while (index < lines.size) {
        val line = lines[index]
        val trimmed = line.trim()
        when {
            trimmed.isEmpty() -> index += 1

            trimmed.startsWith("```") -> {
                val code = mutableListOf<String>()
                index += 1
                while (index < lines.size && !lines[index].trim().startsWith("```")) {
                    code += lines[index]
                    index += 1
                }
                if (index < lines.size) index += 1
                blocks += MarkdownBlock.Code(code.joinToString("\n"))
            }

            headingRegex.matches(trimmed) -> {
                val match = headingRegex.matchEntire(trimmed)!!
                blocks += MarkdownBlock.Heading(
                    level = match.groupValues[1].length,
                    text = match.groupValues[2].trim(),
                )
                index += 1
            }

            bulletRegex.matches(line) -> {
                val items = mutableListOf<String>()
                while (index < lines.size) {
                    val match = bulletRegex.matchEntire(lines[index]) ?: break
                    items += match.groupValues[1].trim()
                    index += 1
                }
                blocks += MarkdownBlock.Bullets(items)
            }

            numberedRegex.matches(line) -> {
                val items = mutableListOf<Pair<String, String>>()
                while (index < lines.size) {
                    val match = numberedRegex.matchEntire(lines[index]) ?: break
                    items += match.groupValues[1] to match.groupValues[2].trim()
                    index += 1
                }
                blocks += MarkdownBlock.Numbered(items)
            }

            quoteRegex.matches(line) -> {
                val quoted = mutableListOf<String>()
                while (index < lines.size) {
                    val match = quoteRegex.matchEntire(lines[index]) ?: break
                    quoted += match.groupValues[1]
                    index += 1
                }
                blocks += MarkdownBlock.Quote(quoted.joinToString("\n").trim())
            }

            else -> {
                val paragraph = mutableListOf<String>()
                while (index < lines.size) {
                    val current = lines[index]
                    if (current.isBlank() || isBlockStart(current)) break
                    paragraph += current.trim()
                    index += 1
                }
                blocks += MarkdownBlock.Paragraph(paragraph.joinToString("\n"))
            }
        }
    }
    return blocks
}

private fun inline(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        if (text.startsWith("**", index)) {
            val end = text.indexOf("**", index + 2)
            if (end > index + 2) {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                    append(text.substring(index + 2, end))
                }
                index = end + 2
                continue
            }
        }
        if (text[index] == '`') {
            val end = text.indexOf('`', index + 1)
            if (end > index + 1) {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        background = AicoCard,
                        color = AicoText,
                    ),
                ) {
                    append(text.substring(index + 1, end))
                }
                index = end + 1
                continue
            }
        }
        if (text[index] == '*') {
            val end = text.indexOf('*', index + 1)
            if (end > index + 1) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(text.substring(index + 1, end))
                }
                index = end + 1
                continue
            }
        }
        append(text[index])
        index += 1
    }
}
