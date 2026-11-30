package com.wusper.code.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class MessageRole {
    USER,
    ASSISTANT,
    SYSTEM_TOOL
}

@Serializable
enum class BlockType {
    THINKING,
    WORKING,
    REPLY,
    RUN,
    SUBAGENT,
    ASK,
    READ,
    WRITE,
    EDIT,
    FETCH,
    TOOL,
    ENV,
    GITHUB,
    PYTHON,
    DONE
}

@Serializable
enum class BlockStatus {
    STREAMING,
    AWAITING_APPROVAL,
    RUNNING,
    COMPLETED,
    REJECTED,
    FAILED
}

@Serializable
data class AgentBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: BlockType,
    val content: String = "",
    val attributes: Map<String, String> = emptyMap(),
    val status: BlockStatus = BlockStatus.STREAMING,
    val output: String = "",
    val exitCode: Int? = null,
    val startedAtMs: Long = System.currentTimeMillis(),
    val finishedAtMs: Long? = null,
    val userResponse: String? = null
)

@Serializable
data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String = "",
    val attachments: List<AttachmentItem> = emptyList(),
    val blocks: List<AgentBlock> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis(),
    val modelUsed: String = "",
    val isInjected: Boolean = false,
    val hasDone: Boolean = false
)

@Serializable
data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val pinned: Boolean = false,
    val workspacePathSnapshot: String = "",
    val messages: List<ChatMessage> = emptyList()
)

data class SessionSummary(
    val id: String,
    val title: String,
    val updatedAtMs: Long,
    val pinned: Boolean,
    val messageCount: Int
)
