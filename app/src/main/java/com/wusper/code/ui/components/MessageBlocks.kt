package com.wusper.code.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wusper.code.data.i18n.AppStrings
import com.wusper.code.data.model.*

@Composable
fun MessageItemView(
    message: ChatMessage,
    strings: AppStrings,
    settings: AppSettings,
    onApproveBlock: (String, Boolean) -> Unit,
    onSubmitAsk: (String, String) -> Unit
) {
    when (message.role) {
        MessageRole.USER -> UserMessageBubble(message, strings)
        MessageRole.ASSISTANT -> AssistantMessageBlocks(
            message = message,
            strings = strings,
            settings = settings,
            onApproveBlock = onApproveBlock,
            onSubmitAsk = onSubmitAsk
        )
        MessageRole.SYSTEM_TOOL -> Unit
    }
}

@Composable
private fun UserMessageBubble(message: ChatMessage, strings: AppStrings) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.End
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (message.isInjected) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.injectedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                    )
                }
            }
            if (message.attachments.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 6.dp)
                ) {
                    message.attachments.forEach { att ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = att.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
            SelectionContainer {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun AssistantMessageBlocks(
    message: ChatMessage,
    strings: AppStrings,
    settings: AppSettings,
    onApproveBlock: (String, Boolean) -> Unit,
    onSubmitAsk: (String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        message.blocks.forEach { block ->
            RenderSingleAgentBlock(
                block = block,
                strings = strings,
                settings = settings,
                onApproveBlock = onApproveBlock,
                onSubmitAsk = onSubmitAsk
            )
        }
    }
}

@Composable
private fun RenderSingleAgentBlock(
    block: AgentBlock,
    strings: AppStrings,
    settings: AppSettings,
    onApproveBlock: (String, Boolean) -> Unit,
    onSubmitAsk: (String, String) -> Unit
) {
    when (block.type) {
        BlockType.THINKING -> CollapsibleTraceBlock(
            icon = Icons.Rounded.Psychology,
            title = strings.thinking,
            content = block.content,
            isStreaming = block.status == BlockStatus.STREAMING,
            defaultExpanded = settings.autoExpandThinking,
            codeFontSizeSp = settings.codeFontSizeSp
        )

        BlockType.WORKING -> CollapsibleTraceBlock(
            icon = Icons.Rounded.Engineering,
            title = strings.working,
            content = block.content,
            isStreaming = block.status == BlockStatus.STREAMING,
            defaultExpanded = settings.autoExpandWorking,
            codeFontSizeSp = settings.codeFontSizeSp
        )

        // <reply>: Real-time intermediate update / immediate reply
        BlockType.REPLY -> ReplyMarkdownBlock(
            content = block.content,
            isStreaming = block.status == BlockStatus.STREAMING && settings.showStreamingCursor,
            codeFontSizeSp = settings.codeFontSizeSp
        )

        // <done>: Formal final report rendered cleanly in full Markdown
        BlockType.DONE -> {
            if (block.content.isNotBlank()) {
                ReplyMarkdownBlock(
                    content = block.content,
                    isStreaming = block.status == BlockStatus.STREAMING && settings.showStreamingCursor,
                    codeFontSizeSp = settings.codeFontSizeSp
                )
            }
        }

        BlockType.RUN -> ActionTerminalBlock(
            block = block,
            icon = Icons.Rounded.Terminal,
            title = strings.commandRun,
            subtitle = block.content,
            strings = strings,
            codeFontSizeSp = settings.codeFontSizeSp,
            onApprove = { onApproveBlock(block.id, true) },
            onReject = { onApproveBlock(block.id, false) }
        )

        BlockType.SUBAGENT -> SubagentBlockCard(
            block = block,
            strings = strings
        )

        BlockType.ASK -> AskWebViewCard(
            block = block,
            strings = strings,
            onSubmitResponse = { payload -> onSubmitAsk(block.id, payload) }
        )

        BlockType.READ, BlockType.WRITE, BlockType.EDIT, BlockType.FETCH, BlockType.TOOL, BlockType.ENV, BlockType.GITHUB, BlockType.PYTHON -> {
            val (icon, title, sub) = when (block.type) {
                BlockType.READ -> Triple(Icons.Rounded.Description, strings.actionRead, block.attributes["path"].orEmpty().ifBlank { block.content })
                BlockType.WRITE -> Triple(Icons.Rounded.EditNote, strings.actionWrite, block.attributes["path"].orEmpty())
                BlockType.EDIT -> Triple(Icons.Rounded.Difference, strings.actionEdit, block.attributes["path"].orEmpty())
                BlockType.FETCH -> Triple(Icons.Rounded.Public, strings.actionFetch, block.content)
                BlockType.TOOL -> Triple(
                    Icons.Rounded.Extension,
                    block.attributes["name"].orEmpty().ifBlank { strings.actionTool },
                    block.attributes["action"].orEmpty()
                )
                BlockType.ENV -> Triple(
                    Icons.Rounded.VpnKey,
                    "ENV",
                    block.content.trim()
                )
                BlockType.GITHUB -> Triple(
                    Icons.Rounded.Code,
                    "GitHub",
                    block.attributes["action"].orEmpty().ifBlank { block.content.lines().firstOrNull().orEmpty() }
                )
                BlockType.PYTHON -> Triple(
                    Icons.Rounded.Terminal,
                    "Python 3.11",
                    block.content.lines().firstOrNull().orEmpty()
                )
                else -> Triple(Icons.Rounded.Build, strings.actionGeneric, "")
            }
            ActionTerminalBlock(
                block = block,
                icon = icon,
                title = title,
                subtitle = sub,
                strings = strings,
                codeFontSizeSp = settings.codeFontSizeSp,
                onApprove = { onApproveBlock(block.id, true) },
                onReject = { onApproveBlock(block.id, false) }
            )
        }
    }
}

/**
 * Single collapsible bar folding ALL non-<done> blocks (thinking, working, live reply,
 * run, file ops, fetch, tool, subagent, ask) between the previous <done> and this <done>.
 */
@Composable
fun FoldedWorkProcessCard(
    blocks: List<AgentBlock>,
    strings: AppStrings,
    settings: AppSettings,
    onApproveBlock: (String, Boolean) -> Unit,
    onSubmitAsk: (String, String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (expanded) strings.collapseWorkProcess else strings.expandWorkProcess,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${blocks.size} ${strings.processItemsUnit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
            ) {
                blocks.forEach { block ->
                    RenderSingleAgentBlock(
                        block = block,
                        strings = strings,
                        settings = settings,
                        onApproveBlock = onApproveBlock,
                        onSubmitAsk = onSubmitAsk
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsibleTraceBlock(
    icon: ImageVector,
    title: String,
    content: String,
    isStreaming: Boolean,
    defaultExpanded: Boolean,
    codeFontSizeSp: Float
) {
    var expanded by remember(defaultExpanded) { mutableStateOf(defaultExpanded) }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { expanded = !expanded }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isStreaming) {
                Spacer(Modifier.width(8.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.weight(1f))
            if (expanded && content.isNotBlank()) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { clipboard.setText(AnnotatedString(content)) }
                )
                Spacer(Modifier.width(10.dp))
            }
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = content,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = (codeFontSizeSp - 1f).coerceAtLeast(10f).sp,
                    lineHeight = (codeFontSizeSp + 5f).sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
            )
        }
    }
}

private sealed interface MdElement {
    data class CodeFence(val lang: String, val code: String) : MdElement
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdElement
    data class TextLines(val lines: List<String>) : MdElement
}

private fun parseMarkdownElements(raw: String): List<MdElement> {
    val result = mutableListOf<MdElement>()
    val fenceRegex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var lastEnd = 0
    for (m in fenceRegex.findAll(raw)) {
        if (m.range.first > lastEnd) {
            extractTablesAndText(raw.substring(lastEnd, m.range.first), result)
        }
        result.add(MdElement.CodeFence(m.groupValues[1], m.groupValues[2].trimEnd()))
        lastEnd = m.range.last + 1
    }
    if (lastEnd < raw.length) {
        extractTablesAndText(raw.substring(lastEnd), result)
    }
    if (result.isEmpty() && raw.isNotBlank()) {
        result.add(MdElement.TextLines(raw.lines()))
    }
    return result
}

private fun isTableSeparatorLine(line: String): Boolean {
    val t = line.trim()
    if (!t.contains('|') || !t.contains('-')) return false
    val cells = splitTableRow(t)
    return cells.isNotEmpty() && cells.all { cell ->
        val c = cell.trim()
        c.isNotEmpty() && c.all { it == '-' || it == ':' }
    }
}

private fun splitTableRow(line: String): List<String> {
    var s = line.trim()
    if (s.startsWith("|")) s = s.substring(1)
    if (s.endsWith("|")) s = s.substring(0, s.length - 1)
    return s.split("|").map { it.trim() }
}

private fun extractTablesAndText(chunk: String, out: MutableList<MdElement>) {
    val lines = chunk.lines()
    val textBuf = mutableListOf<String>()
    var i = 0
    while (i < lines.size) {
        if (i + 1 < lines.size && lines[i].contains('|') && isTableSeparatorLine(lines[i + 1])) {
            if (textBuf.any { it.isNotBlank() }) {
                out.add(MdElement.TextLines(textBuf.toList()))
                textBuf.clear()
            } else {
                textBuf.clear()
            }
            val headers = splitTableRow(lines[i])
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && lines[i].trim().contains('|')) {
                rows.add(splitTableRow(lines[i]))
                i++
            }
            out.add(MdElement.Table(headers, rows))
        } else {
            textBuf.add(lines[i])
            i++
        }
    }
    if (textBuf.any { it.isNotBlank() }) {
        out.add(MdElement.TextLines(textBuf.toList()))
    }
}

/**
 * Full native Jetpack Compose Markdown renderer supporting:
 * Headings (#/##/###), bold, italic, inline code, strikethrough, links,
 * bullet/numbered lists, blockquotes, horizontal dividers, Markdown Tables, and fenced code blocks.
 */
@Composable
private fun ReplyMarkdownBlock(
    content: String,
    isStreaming: Boolean,
    codeFontSizeSp: Float
) {
    val clipboard = LocalClipboardManager.current
    val elements = remember(content) { parseMarkdownElements(content) }
    val inlineCodeBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val onSurface = MaterialTheme.colorScheme.onSurface
    val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        elements.forEachIndexed { elemIdx, elem ->
            when (elem) {
                is MdElement.CodeFence -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = null,
                                tint = onSurfaceVar,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = elem.lang.ifBlank { "code" },
                                style = MaterialTheme.typography.labelSmall,
                                color = onSurfaceVar,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = onSurfaceVar,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { clipboard.setText(AnnotatedString(elem.code)) }
                            )
                        }
                        SelectionContainer {
                            Text(
                                text = elem.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = codeFontSizeSp.sp,
                                    lineHeight = (codeFontSizeSp + 6f).sp
                                ),
                                color = onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            )
                        }
                    }
                }

                is MdElement.Table -> {
                    val colCount = maxOf(elem.headers.size, elem.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        // Header Row
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(vertical = 10.dp, horizontal = 8.dp)
                        ) {
                            for (c in 0 until colCount) {
                                val cellText = elem.headers.getOrNull(c).orEmpty()
                                Text(
                                    text = parseInlineMarkdown(cellText, inlineCodeBg, onSurface),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = onSurface,
                                    modifier = Modifier
                                        .widthIn(min = 120.dp, max = 320.dp)
                                        .padding(horizontal = 8.dp)
                                )
                            }
                        }
                        // Data Rows
                        elem.rows.forEachIndexed { rIdx, row ->
                            if (rIdx > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                            Row(
                                modifier = Modifier
                                    .background(
                                        if (rIdx % 2 == 1) MaterialTheme.colorScheme.surfaceContainerLow
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    )
                                    .padding(vertical = 9.dp, horizontal = 8.dp)
                            ) {
                                for (c in 0 until colCount) {
                                    val cellText = row.getOrNull(c).orEmpty()
                                    Text(
                                        text = parseInlineMarkdown(cellText, inlineCodeBg, onSurface),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = onSurface,
                                        modifier = Modifier
                                            .widthIn(min = 120.dp, max = 320.dp)
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                is MdElement.TextLines -> {
                    val lines = elem.lines
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            lines.forEachIndexed { lineIdx, rawLine ->
                                val isLastOverall = isStreaming && elemIdx == elements.lastIndex && lineIdx == lines.lastIndex
                                val cursor = if (isLastOverall) " ▍" else ""
                                val trimmed = rawLine.trim()
                                when {
                                    trimmed.isEmpty() -> Spacer(Modifier.height(2.dp))
                                    trimmed == "---" || trimmed == "***" -> {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    }
                                    trimmed.startsWith("### ") -> {
                                        Text(
                                            text = parseInlineMarkdown(trimmed.removePrefix("### ") + cursor, inlineCodeBg, onSurface),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = onSurface,
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                    trimmed.startsWith("## ") -> {
                                        Text(
                                            text = parseInlineMarkdown(trimmed.removePrefix("## ") + cursor, inlineCodeBg, onSurface),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = onSurface,
                                            modifier = Modifier.padding(top = 6.dp)
                                        )
                                    }
                                    trimmed.startsWith("# ") -> {
                                        Text(
                                            text = parseInlineMarkdown(trimmed.removePrefix("# ") + cursor, inlineCodeBg, onSurface),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                            color = onSurface,
                                            modifier = Modifier.padding(top = 8.dp)
                                        )
                                    }
                                    trimmed.startsWith("> ") -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .heightIn(min = 18.dp)
                                                    .background(onSurfaceVar)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = parseInlineMarkdown(trimmed.removePrefix("> ") + cursor, inlineCodeBg, onSurfaceVar),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = onSurfaceVar
                                            )
                                        }
                                    }
                                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                                        Row(modifier = Modifier.padding(start = 6.dp)) {
                                            Text("•  ", style = MaterialTheme.typography.bodyLarge, color = onSurfaceVar)
                                            Text(
                                                text = parseInlineMarkdown(trimmed.drop(2) + cursor, inlineCodeBg, onSurface),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Regex("""^\d+\.\s+""").containsMatchIn(trimmed) -> {
                                        val dotIdx = trimmed.indexOf('.')
                                        val num = trimmed.substring(0, dotIdx + 1)
                                        val rest = trimmed.substring(dotIdx + 1).trimStart()
                                        Row(modifier = Modifier.padding(start = 6.dp)) {
                                            Text("$num ", style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium), color = onSurfaceVar)
                                            Text(
                                                text = parseInlineMarkdown(rest + cursor, inlineCodeBg, onSurface),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    else -> {
                                        Text(
                                            text = parseInlineMarkdown(rawLine + cursor, inlineCodeBg, onSurface),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseInlineMarkdown(
    text: String,
    inlineCodeBg: Color,
    defaultColor: Color
): AnnotatedString = buildAnnotatedString {
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|`[^`]+`|~~[^~]+~~|\*[^*]+\*|\[([^\]]+)\]\(([^)]+)\))""")
    var lastIdx = 0
    for (match in tokenRegex.findAll(text)) {
        if (match.range.first > lastIdx) {
            append(text.substring(lastIdx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = defaultColor)) {
                    append(token.substring(2, token.length - 2))
                }
            }
            token.startsWith("`") && token.endsWith("`") -> {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = inlineCodeBg,
                        color = defaultColor,
                        fontSize = 13.sp
                    )
                ) {
                    append(" ${token.substring(1, token.length - 1)} ")
                }
            }
            token.startsWith("~~") && token.endsWith("~~") -> {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                    append(token.substring(2, token.length - 2))
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(token.substring(1, token.length - 1))
                }
            }
            token.startsWith("[") -> {
                val label = match.groupValues[2]
                withStyle(SpanStyle(textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium)) {
                    append(label)
                }
            }
            else -> append(token)
        }
        lastIdx = match.range.last + 1
    }
    if (lastIdx < text.length) {
        append(text.substring(lastIdx))
    }
}

@Composable
private fun ActionTerminalBlock(
    block: AgentBlock,
    icon: ImageVector,
    title: String,
    subtitle: String,
    strings: AppStrings,
    codeFontSizeSp: Float,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    var expanded by remember(block.status) {
        mutableStateOf(block.status == BlockStatus.AWAITING_APPROVAL || block.status == BlockStatus.RUNNING)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle.replace('\n', ' '),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            StatusPill(block.status, block.exitCode, strings)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }

        if (block.status == BlockStatus.AWAITING_APPROVAL) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onApprove)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.approve,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        .clickable(onClick = onReject)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.reject,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        AnimatedVisibility(visible = expanded && (block.content.isNotBlank() || block.output.isNotBlank())) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (block.type == BlockType.RUN) {
                    SelectionContainer {
                        Text(
                            text = "$ ${block.content}",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                fontSize = codeFontSizeSp.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (block.output.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            text = block.output,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = (codeFontSizeSp - 1f).coerceAtLeast(10f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubagentBlockCard(
    block: AgentBlock,
    strings: AppStrings
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { expanded = !expanded }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Hub,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.subagent,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = block.content.replace('\n', ' '),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(block.status, null, strings)
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = block.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (block.output.isNotBlank()) {
                    Text(
                        text = block.output,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: BlockStatus, exitCode: Int?, strings: AppStrings) {
    val label = when (status) {
        BlockStatus.STREAMING -> "..."
        BlockStatus.AWAITING_APPROVAL -> strings.awaitingApproval
        BlockStatus.RUNNING -> strings.running
        BlockStatus.COMPLETED -> if (exitCode != null) "exit $exitCode" else strings.completed
        BlockStatus.REJECTED -> strings.rejected
        BlockStatus.FAILED -> if (exitCode != null) "exit $exitCode" else strings.failed
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (status == BlockStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
