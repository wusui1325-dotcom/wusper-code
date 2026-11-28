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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
        MessageRole.USER -> UserMessageBubble(message)
        MessageRole.ASSISTANT -> AssistantMessageBlocks(
            message = message,
            strings = strings,
            settings = settings,
            onApproveBlock = onApproveBlock,
            onSubmitAsk = onSubmitAsk
        )
        MessageRole.SYSTEM_TOOL -> {
            // Internal tool feedback injected into LLM context — kept hidden from main chat stream
        }
    }
}

@Composable
private fun UserMessageBubble(message: ChatMessage) {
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
                        text = "Injected",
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

                BlockType.REPLY -> ReplyMarkdownBlock(
                    content = block.content,
                    isStreaming = block.status == BlockStatus.STREAMING && settings.showStreamingCursor,
                    codeFontSizeSp = settings.codeFontSizeSp
                )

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

                BlockType.READ, BlockType.WRITE, BlockType.EDIT, BlockType.FETCH, BlockType.TOOL -> {
                    val (icon, title, sub) = when (block.type) {
                        BlockType.READ -> Triple(Icons.Rounded.Description, "Read", block.attributes["path"].orEmpty().ifBlank { block.content })
                        BlockType.WRITE -> Triple(Icons.Rounded.EditNote, "Write", block.attributes["path"].orEmpty())
                        BlockType.EDIT -> Triple(Icons.Rounded.Difference, "Edit", block.attributes["path"].orEmpty())
                        BlockType.FETCH -> Triple(Icons.Rounded.Public, "Fetch", block.content)
                        BlockType.TOOL -> Triple(
                            Icons.Rounded.Extension,
                            block.attributes["name"].orEmpty().ifBlank { "Tool" },
                            block.attributes["action"].orEmpty()
                        )
                        else -> Triple(Icons.Rounded.Build, "Action", "")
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

                BlockType.DONE -> {
                    // Destroyed & never rendered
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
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
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            SelectionContainer {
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
}

@Composable
private fun ReplyMarkdownBlock(
    content: String,
    isStreaming: Boolean,
    codeFontSizeSp: Float
) {
    val clipboard = LocalClipboardManager.current
    val segments = remember(content) { splitCodeFences(content) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEachIndexed { idx, seg ->
            if (seg.isCode) {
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = seg.lang.ifBlank { "code" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(15.dp)
                                .clickable { clipboard.setText(AnnotatedString(seg.text)) }
                        )
                    }
                    SelectionContainer {
                        Text(
                            text = seg.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = codeFontSizeSp.sp,
                                lineHeight = (codeFontSizeSp + 6f).sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(12.dp)
                        )
                    }
                }
            } else {
                val suffix = if (isStreaming && idx == segments.lastIndex) " ▍" else ""
                SelectionContainer {
                    Text(
                        text = seg.text + suffix,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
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
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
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

private data class MdSegment(val text: String, val isCode: Boolean, val lang: String = "")

private fun splitCodeFences(raw: String): List<MdSegment> {
    val result = mutableListOf<MdSegment>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    var lastEnd = 0
    for (m in regex.findAll(raw)) {
        if (m.range.first > lastEnd) {
            val plain = raw.substring(lastEnd, m.range.first).trim()
            if (plain.isNotEmpty()) result.add(MdSegment(plain, isCode = false))
        }
        result.add(MdSegment(m.groupValues[2].trimEnd(), isCode = true, lang = m.groupValues[1]))
        lastEnd = m.range.last + 1
    }
    if (lastEnd < raw.length) {
        val tail = raw.substring(lastEnd).trim()
        if (tail.isNotEmpty()) result.add(MdSegment(tail, isCode = false))
    }
    if (result.isEmpty() && raw.isNotBlank()) {
        result.add(MdSegment(raw, isCode = false))
    }
    return result
}
