package com.wusper.code.core.parser

import com.wusper.code.data.model.AgentBlock
import com.wusper.code.data.model.BlockStatus
import com.wusper.code.data.model.BlockType

/**
 * Incremental streaming XML-like tag parser for Wusper Code's Agent Harness.
 *
 * Supported tags:
 *  - <thinking>...</thinking> (alias <think>)
 *  - <working>...</working>   (alias <work>)
 *  - <reply>...</reply>
 *  - <run>...</run>
 *  - <subagent>...</subagent> (also tolerates </sunagent>)
 *  - <ask>...</ask>           (preserves arbitrary inner HTML tags until </ask>)
 *  - <done>...</done>         (discards inner content; signals loop termination)
 *  - <read path="...">...</read>
 *  - <write path="...">...</write>
 *  - <edit path="...">...</edit>
 *  - <fetch>...</fetch>
 *  - <tool name="..." action="...">...</tool>
 */
class AgentStreamParser {

    private val blocks = mutableListOf<AgentBlock>()
    private var currentBlockIndex: Int = -1
    private var currentTagName: String? = null
    private var pendingBuffer = StringBuilder()
    private var discardedDone = false

    val hasDone: Boolean
        get() = discardedDone

    fun currentBlocks(): List<AgentBlock> = blocks.toList()

    /**
     * Feeds native API reasoning_content (e.g. DeepSeek R1 / o3) directly into a THINKING block.
     */
    fun feedReasoningDelta(delta: String) {
        if (delta.isEmpty()) return
        val idx = currentBlockIndex
        if (idx >= 0 && blocks[idx].type == BlockType.THINKING && currentTagName == "__api_reasoning__") {
            val b = blocks[idx]
            blocks[idx] = b.copy(content = b.content + delta)
        } else {
            closeCurrentBlockIfOpen()
            blocks.add(
                AgentBlock(
                    type = BlockType.THINKING,
                    content = delta,
                    status = BlockStatus.STREAMING
                )
            )
            currentBlockIndex = blocks.lastIndex
            currentTagName = "__api_reasoning__"
        }
    }

    /**
     * Feeds streaming content chunks from the LLM.
     */
    fun feedContentDelta(delta: String) {
        if (delta.isEmpty()) return
        if (currentTagName == "__api_reasoning__") {
            closeCurrentBlockIfOpen()
        }
        pendingBuffer.append(delta)
        processBuffer(isFinal = false)
    }

    /**
     * Finalizes any remaining buffered text when the stream finishes.
     */
    fun finishStream() {
        processBuffer(isFinal = true)
        closeCurrentBlockIfOpen()
    }

    private fun processBuffer(isFinal: Boolean) {
        while (pendingBuffer.isNotEmpty()) {
            val activeTag = currentTagName
            if (activeTag == null) {
                // Outside any explicit tag
                val openIdx = pendingBuffer.indexOf('<')
                if (openIdx == -1) {
                    appendImplicitReply(pendingBuffer.toString())
                    pendingBuffer.clear()
                    return
                }
                if (openIdx > 0) {
                    val before = pendingBuffer.substring(0, openIdx)
                    if (before.isNotBlank()) {
                        appendImplicitReply(before)
                    }
                    pendingBuffer.delete(0, openIdx)
                }

                // Now pendingBuffer starts with '<'
                val closeBracket = pendingBuffer.indexOf('>')
                if (closeBracket == -1) {
                    if (isFinal) {
                        appendImplicitReply(pendingBuffer.toString())
                        pendingBuffer.clear()
                    }
                    return
                }

                val tagToken = pendingBuffer.substring(0, closeBracket + 1)
                val parsed = parseOpenTag(tagToken)
                if (parsed != null) {
                    pendingBuffer.delete(0, closeBracket + 1)
                    if (parsed.type == BlockType.DONE) {
                        // <done> is the formal final report & completion signal
                        closeCurrentBlockIfOpen()
                        discardedDone = true
                        val block = AgentBlock(
                            type = BlockType.DONE,
                            content = "",
                            attributes = parsed.attributes,
                            status = BlockStatus.STREAMING
                        )
                        blocks.add(block)
                        currentBlockIndex = blocks.lastIndex
                        currentTagName = "done"
                    } else {
                        closeCurrentBlockIfOpen()
                        val block = AgentBlock(
                            type = parsed.type,
                            content = "",
                            attributes = parsed.attributes,
                            status = BlockStatus.STREAMING
                        )
                        blocks.add(block)
                        currentBlockIndex = blocks.lastIndex
                        currentTagName = parsed.canonicalTag
                    }
                } else {
                    // Not a recognized protocol tag; emit '<' as literal text
                    appendImplicitReply(pendingBuffer.substring(0, 1))
                    pendingBuffer.delete(0, 1)
                }
            } else {
                // Inside an active tag: scan for its matching closing tag
                val closingCandidates = closingTagsFor(activeTag)
                var matchPos = -1
                var matchLen = 0
                val bufStr = pendingBuffer.toString()
                val lowerBuf = bufStr.lowercase()

                for (cand in closingCandidates) {
                    val pos = lowerBuf.indexOf(cand)
                    if (pos != -1 && (matchPos == -1 || pos < matchPos)) {
                        matchPos = pos
                        matchLen = cand.length
                    }
                }

                if (matchPos != -1) {
                    val chunk = bufStr.substring(0, matchPos)
                    if (true) {
                        appendToCurrentBlock(chunk)
                    }
                    pendingBuffer.delete(0, matchPos + matchLen)
                    closeCurrentBlockIfOpen()
                } else {
                    // No complete closing tag yet. Keep a tail safeguard for partial closing tags like "</th"
                    val maxTail = closingCandidates.maxOf { it.length } - 1
                    if (!isFinal && pendingBuffer.length > maxTail) {
                        val safeLen = pendingBuffer.length - maxTail
                        val safeChunk = pendingBuffer.substring(0, safeLen)
                        if (true) {
                            appendToCurrentBlock(safeChunk)
                        }
                        pendingBuffer.delete(0, safeLen)
                        return
                    } else if (isFinal) {
                        if (true) {
                            appendToCurrentBlock(pendingBuffer.toString())
                        }
                        pendingBuffer.clear()
                        return
                    } else {
                        return
                    }
                }
            }
        }
    }

    private fun appendToCurrentBlock(text: String) {
        if (text.isEmpty() || currentBlockIndex !in blocks.indices) return
        val b = blocks[currentBlockIndex]
        blocks[currentBlockIndex] = b.copy(content = b.content + text)
    }

    private fun appendImplicitReply(text: String) {
        if (text.isEmpty()) return
        if (blocks.isNotEmpty() && blocks.last().type == BlockType.REPLY && blocks.last().status == BlockStatus.STREAMING) {
            val last = blocks.last()
            blocks[blocks.lastIndex] = last.copy(content = last.content + text)
        } else if (text.isNotBlank()) {
            blocks.add(
                AgentBlock(
                    type = BlockType.REPLY,
                    content = text,
                    status = BlockStatus.STREAMING
                )
            )
        }
    }

    private fun closeCurrentBlockIfOpen() {
        if (currentBlockIndex in blocks.indices) {
            val b = blocks[currentBlockIndex]
            if (b.status == BlockStatus.STREAMING) {
                val nextStatus = when (b.type) {
                    BlockType.THINKING, BlockType.WORKING, BlockType.REPLY -> BlockStatus.COMPLETED
                    else -> BlockStatus.COMPLETED
                }
                blocks[currentBlockIndex] = b.copy(
                    content = b.content.trim(),
                    status = nextStatus,
                    finishedAtMs = System.currentTimeMillis()
                )
            }
        }
        // Also finalize any trailing implicit reply block
        if (blocks.isNotEmpty() && blocks.last().type == BlockType.REPLY && blocks.last().status == BlockStatus.STREAMING && currentTagName == null) {
            val last = blocks.last()
            blocks[blocks.lastIndex] = last.copy(
                content = last.content.trim(),
                status = BlockStatus.COMPLETED,
                finishedAtMs = System.currentTimeMillis()
            )
        }
        currentBlockIndex = -1
        currentTagName = null
    }

    private data class ParsedOpenTag(
        val canonicalTag: String,
        val type: BlockType,
        val attributes: Map<String, String>
    )

    private fun parseOpenTag(token: String): ParsedOpenTag? {
        if (!token.startsWith("<") || !token.endsWith(">") || token.startsWith("</")) return null
        val inner = token.substring(1, token.length - 1).trim()
        if (inner.isEmpty()) return null

        val parts = inner.split(Regex("\\s+"), limit = 2)
        val rawName = parts[0].lowercase()
        val attrPart = if (parts.size > 1) parts[1] else ""
        val attrs = parseAttributes(attrPart)

        return when (rawName) {
            "thinking", "think" -> ParsedOpenTag(rawName, BlockType.THINKING, attrs)
            "working", "work" -> ParsedOpenTag(rawName, BlockType.WORKING, attrs)
            "reply" -> ParsedOpenTag("reply", BlockType.REPLY, attrs)
            "run" -> ParsedOpenTag("run", BlockType.RUN, attrs)
            "subagent" -> ParsedOpenTag("subagent", BlockType.SUBAGENT, attrs)
            "ask" -> ParsedOpenTag("ask", BlockType.ASK, attrs)
            "done" -> ParsedOpenTag("done", BlockType.DONE, attrs)
            "read" -> ParsedOpenTag("read", BlockType.READ, attrs)
            "write" -> ParsedOpenTag("write", BlockType.WRITE, attrs)
            "edit" -> ParsedOpenTag("edit", BlockType.EDIT, attrs)
            "fetch" -> ParsedOpenTag("fetch", BlockType.FETCH, attrs)
            "tool" -> ParsedOpenTag("tool", BlockType.TOOL, attrs)
            "env" -> ParsedOpenTag("env", BlockType.ENV, attrs)
            "github" -> ParsedOpenTag("github", BlockType.GITHUB, attrs)
            "python" -> ParsedOpenTag("python", BlockType.PYTHON, attrs)
            else -> null
        }
    }

    private fun closingTagsFor(openTag: String): List<String> = when (openTag) {
        "thinking" -> listOf("</thinking>", "</think>")
        "think" -> listOf("</think>", "</thinking>")
        "working" -> listOf("</working>", "</work>")
        "work" -> listOf("</work>", "</working>")
        "subagent" -> listOf("</subagent>", "</sunagent>")
        else -> listOf("</$openTag>")
    }

    private fun parseAttributes(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<String, String>()
        val regex = Regex("""([a-zA-Z0-9_-]+)\s*=\s*["']([^"']*)["']""")
        for (match in regex.findAll(raw)) {
            result[match.groupValues[1].lowercase()] = match.groupValues[2]
        }
        return result
    }
}
