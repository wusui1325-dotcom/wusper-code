package com.wusper.code.core.agent

import com.wusper.code.core.llm.LlmClient
import com.wusper.code.core.llm.LlmMessage
import com.wusper.code.core.parser.AgentStreamParser
import com.wusper.code.core.shell.LinuxShellExecutor
import com.wusper.code.core.shell.ShellSafetyClassifier
import com.wusper.code.core.tools.ToolExecutor
import com.wusper.code.data.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue

/**
 * Autonomous multi-step Agent Harness for Wusper Code.
 *
 * Features:
 * - Real-time streaming XML tag parsing
 * - Continues automatically until <done> is emitted (or max steps / cancellation)
 * - <done> content is discarded and never rendered
 * - Mid-run user message injection / steering
 * - Permission-gated local Linux shell execution & file ops
 * - Interactive HTML <ask> suspension + user callback
 * - Recursive <subagent> execution with isolated context
 */
class AgentEngine(
    private val llmClient: LlmClient = LlmClient(),
    private val shellExecutor: LinuxShellExecutor = LinuxShellExecutor(),
    private val toolExecutor: ToolExecutor = ToolExecutor(),
    private val contextBuilder: ContextBuilder = ContextBuilder()
) {
    private val pendingApprovals = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val pendingAsks = ConcurrentHashMap<String, CompletableDeferred<String>>()
    private val injectedQueue = ConcurrentLinkedQueue<ChatMessage>()

    fun submitApproval(blockId: String, approved: Boolean) {
        pendingApprovals.remove(blockId)?.complete(approved)
    }

    fun submitAskResponse(blockId: String, responsePayload: String) {
        pendingAsks.remove(blockId)?.complete(responsePayload)
    }

    fun enqueueUserInjection(message: ChatMessage) {
        injectedQueue.add(message)
    }

    fun cancelAllPending() {
        pendingApprovals.values.forEach { it.cancel() }
        pendingApprovals.clear()
        pendingAsks.values.forEach { it.cancel() }
        pendingAsks.clear()
        injectedQueue.clear()
    }

    suspend fun runAgentLoop(
        initialHistory: List<ChatMessage>,
        settingsProvider: () -> AppSettings,
        workspaceDir: File,
        depth: Int = 0,
        onHistoryUpdated: (List<ChatMessage>) -> Unit
    ): List<ChatMessage> {
        val history = initialHistory.toMutableList()
        val initialSettings = settingsProvider()
        val envDiag = runCatching { shellExecutor.inspectEnvironment(workspaceDir, initialSettings) }.getOrDefault("")
        val maxSteps = initialSettings.maxAgentSteps.coerceIn(1, 100)

        for (step in 1..maxSteps) {
            currentCoroutineContext().ensureActive()

            // Drain any mid-run user injections before calling LLM
            var drained = false
            while (true) {
                val injected = injectedQueue.poll() ?: break
                history.add(injected)
                drained = true
            }
            if (drained) onHistoryUpdated(history.toList())

            val settings = settingsProvider()
            val systemPrompt = contextBuilder.buildSystemPrompt(
                settings = settings,
                workspaceDir = workspaceDir,
                envDiagnostics = envDiag,
                isSubagent = depth > 0
            )
            val llmMessages = contextBuilder.buildConversationMessages(systemPrompt, history, settings)

            val parser = AgentStreamParser()
            val assistantMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                modelUsed = if (depth > 0 && settings.subagentModelOverride.isNotBlank()) {
                    settings.subagentModelOverride
                } else settings.selectedModel
            )
            history.add(assistantMsg)
            val assistantIndex = history.lastIndex
            onHistoryUpdated(history.toList())

            val modelToUse = if (depth > 0 && settings.subagentModelOverride.isNotBlank()) {
                settings.subagentModelOverride
            } else settings.selectedModel

            val streamResult = llmClient.streamChat(
                settings = settings,
                modelOverride = modelToUse,
                messages = llmMessages,
                onReasoningDelta = { delta ->
                    parser.feedReasoningDelta(delta)
                    history[assistantIndex] = history[assistantIndex].copy(blocks = parser.currentBlocks())
                    onHistoryUpdated(history.toList())
                },
                onContentDelta = { delta ->
                    parser.feedContentDelta(delta)
                    history[assistantIndex] = history[assistantIndex].copy(blocks = parser.currentBlocks())
                    onHistoryUpdated(history.toList())
                }
            )

            parser.finishStream()

            if (streamResult.isFailure) {
                val err = streamResult.exceptionOrNull()
                if (err is CancellationException) throw err
                val errBlock = AgentBlock(
                    type = BlockType.REPLY,
                    content = "**Agent Error:** ${err?.message ?: "Unknown network/API error"}",
                    status = BlockStatus.FAILED
                )
                history[assistantIndex] = history[assistantIndex].copy(
                    blocks = parser.currentBlocks() + errBlock
                )
                onHistoryUpdated(history.toList())
                break
            }

            val parsedBlocks = parser.currentBlocks().toMutableList()
            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
            onHistoryUpdated(history.toList())

            // Execute actionable blocks in order
            val toolFeedbackParts = mutableListOf<String>()
            var executedAnyAction = false

            for (i in parsedBlocks.indices) {
                currentCoroutineContext().ensureActive()
                val block = parsedBlocks[i]
                when (block.type) {
                    BlockType.RUN -> {
                        executedAnyAction = true
                        val updated = handleRunBlock(
                            block = block,
                            workspaceDir = workspaceDir,
                            settings = settingsProvider(),
                            onUpdate = { b ->
                                parsedBlocks[i] = b
                                history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                onHistoryUpdated(history.toList())
                            }
                        )
                        toolFeedbackParts.add(
                            "<tool_result type=\"run\" exit_code=\"${updated.exitCode ?: -1}\" status=\"${updated.status.name}\">\n${updated.output}\n</tool_result>"
                        )
                    }

                    BlockType.READ -> {
                        executedAnyAction = true
                        val path = block.attributes["path"].orEmpty().ifBlank { block.content.trim() }
                        val res = toolExecutor.readFile(path, workspaceDir, settingsProvider())
                        parsedBlocks[i] = block.copy(
                            status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                            output = res.output,
                            finishedAtMs = System.currentTimeMillis()
                        )
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())
                        toolFeedbackParts.add("<tool_result type=\"read\" path=\"$path\" ok=\"${res.ok}\">\n${res.output}\n</tool_result>")
                    }

                    BlockType.WRITE -> {
                        executedAnyAction = true
                        val path = block.attributes["path"].orEmpty()
                        val curSettings = settingsProvider()
                        val approved = if (curSettings.permissionLevel == PermissionLevel.ALWAYS_REVIEW ||
                            curSettings.permissionLevel == PermissionLevel.AUTO_REVIEW
                        ) {
                            awaitApproval(block) { b ->
                                parsedBlocks[i] = b
                                history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                onHistoryUpdated(history.toList())
                            }
                        } else true

                        if (!approved) {
                            parsedBlocks[i] = block.copy(status = BlockStatus.REJECTED, output = "User rejected file write.")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"write\" path=\"$path\" ok=\"false\">User rejected write operation.</tool_result>")
                        } else {
                            val res = toolExecutor.writeFile(path, block.content, workspaceDir, curSettings)
                            parsedBlocks[i] = block.copy(
                                status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                                output = res.output,
                                finishedAtMs = System.currentTimeMillis()
                            )
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"write\" path=\"$path\" ok=\"${res.ok}\">${res.output}</tool_result>")
                        }
                    }

                    BlockType.EDIT -> {
                        executedAnyAction = true
                        val path = block.attributes["path"].orEmpty()
                        val curSettings = settingsProvider()
                        val approved = if (curSettings.permissionLevel == PermissionLevel.ALWAYS_REVIEW ||
                            curSettings.permissionLevel == PermissionLevel.AUTO_REVIEW
                        ) {
                            awaitApproval(block) { b ->
                                parsedBlocks[i] = b
                                history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                onHistoryUpdated(history.toList())
                            }
                        } else true

                        if (!approved) {
                            parsedBlocks[i] = block.copy(status = BlockStatus.REJECTED, output = "User rejected edit.")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"edit\" path=\"$path\" ok=\"false\">User rejected edit.</tool_result>")
                        } else {
                            val res = toolExecutor.editFile(path, block.content, workspaceDir, curSettings)
                            parsedBlocks[i] = block.copy(
                                status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                                output = res.output,
                                finishedAtMs = System.currentTimeMillis()
                            )
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"edit\" path=\"$path\" ok=\"${res.ok}\">${res.output}</tool_result>")
                        }
                    }

                    BlockType.FETCH -> {
                        executedAnyAction = true
                        parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING)
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())

                        val res = toolExecutor.fetchUrl(block.content.trim(), settingsProvider())
                        parsedBlocks[i] = block.copy(
                            status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                            output = res.output,
                            finishedAtMs = System.currentTimeMillis()
                        )
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())
                        toolFeedbackParts.add("<tool_result type=\"fetch\" ok=\"${res.ok}\">\n${res.output}\n</tool_result>")
                    }

                    BlockType.TOOL -> {
                        executedAnyAction = true
                        val toolName = block.attributes["name"].orEmpty()
                        val action = block.attributes["action"].orEmpty()
                        parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING)
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())

                        val res = toolExecutor.executeExternalTool(toolName, action, block.content, settingsProvider())
                        parsedBlocks[i] = block.copy(
                            status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                            output = res.output,
                            finishedAtMs = System.currentTimeMillis()
                        )
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())
                        toolFeedbackParts.add("<tool_result type=\"tool\" name=\"$toolName\" action=\"$action\" ok=\"${res.ok}\">\n${res.output}\n</tool_result>")
                    }

                    BlockType.SUBAGENT -> {
                        executedAnyAction = true
                        val curSettings = settingsProvider()
                        if (depth >= curSettings.subagentMaxDepth) {
                            val msg = "Subagent depth limit (${curSettings.subagentMaxDepth}) reached."
                            parsedBlocks[i] = block.copy(status = BlockStatus.FAILED, output = msg)
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"subagent\" ok=\"false\">$msg</tool_result>")
                        } else {
                            parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING, output = "Running subagent...")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())

                            val childEngine = AgentEngine(llmClient, shellExecutor, toolExecutor, contextBuilder)
                            val childInit = listOf(ChatMessage(role = MessageRole.USER, text = block.content))
                            val childFinal = childEngine.runAgentLoop(
                                initialHistory = childInit,
                                settingsProvider = settingsProvider,
                                workspaceDir = workspaceDir,
                                depth = depth + 1,
                                onHistoryUpdated = { childHist ->
                                    val preview = childHist
                                        .filter { it.role == MessageRole.ASSISTANT }
                                        .flatMap { it.blocks }
                                        .lastOrNull { it.type == BlockType.REPLY || it.type == BlockType.WORKING }
                                        ?.content?.take(300).orEmpty()
                                    if (preview.isNotBlank()) {
                                        parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING, output = preview)
                                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                        onHistoryUpdated(history.toList())
                                    }
                                }
                            )
                            val subReply = childFinal
                                .filter { it.role == MessageRole.ASSISTANT }
                                .flatMap { it.blocks }
                                .filter { it.type == BlockType.REPLY }
                                .joinToString("\n\n") { it.content }
                                .ifBlank { "(subagent produced no reply)" }

                            parsedBlocks[i] = block.copy(
                                status = BlockStatus.COMPLETED,
                                output = subReply,
                                finishedAtMs = System.currentTimeMillis()
                            )
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"subagent\" ok=\"true\">\n$subReply\n</tool_result>")
                        }
                    }

                    BlockType.ASK -> {
                        executedAnyAction = true
                        val deferred = CompletableDeferred<String>()
                        pendingAsks[block.id] = deferred
                        parsedBlocks[i] = block.copy(status = BlockStatus.AWAITING_APPROVAL)
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())

                        val userReply = deferred.await()
                        parsedBlocks[i] = block.copy(
                            status = BlockStatus.COMPLETED,
                            userResponse = userReply,
                            output = userReply,
                            finishedAtMs = System.currentTimeMillis()
                        )
                        history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                        onHistoryUpdated(history.toList())
                        toolFeedbackParts.add("<user_ask_response>\n$userReply\n</user_ask_response>")
                    }

                    else -> Unit
                }
            }

            // If <done> was emitted, destroy its content (already discarded by parser) and finish cleanly
            if (parser.hasDone && injectedQueue.isEmpty()) {
                break
            }

            // Append tool results back into conversation history for the next loop iteration
            if (toolFeedbackParts.isNotEmpty()) {
                history.add(
                    ChatMessage(
                        role = MessageRole.SYSTEM_TOOL,
                        text = toolFeedbackParts.joinToString("\n\n")
                    )
                )
                onHistoryUpdated(history.toList())
                continue
            }

            // No <done> yet, and no tool action was executed in this turn.
            // If user injected a message mid-run, continue; otherwise nudge agent to continue or emit <done>.
            if (injectedQueue.isNotEmpty()) {
                continue
            }
            if (!executedAnyAction) {
                // Allow agent to continue if it only gave an intermediate <reply>/<working> without <done>,
                // up to a clean continuation prompt
                history.add(
                    ChatMessage(
                        role = MessageRole.SYSTEM_TOOL,
                        text = "<system_continue>You have not emitted <done></done>. Continue executing the next step, or emit <done></done> if finished.</system_continue>"
                    )
                )
                onHistoryUpdated(history.toList())
            }
        }

        return history.toList()
    }

    private suspend fun handleRunBlock(
        block: AgentBlock,
        workspaceDir: File,
        settings: AppSettings,
        onUpdate: (AgentBlock) -> Unit
    ): AgentBlock {
        val cmd = block.content.trim()
        val needsApproval = ShellSafetyClassifier.requiresUserApproval(
            command = cmd,
            permissionLevel = settings.permissionLevel,
            whitelistCsv = settings.safeCommandsWhitelist,
            workspaceDirPath = workspaceDir.absolutePath
        )

        if (needsApproval) {
            val approved = awaitApproval(block, onUpdate)
            if (!approved) {
                val rejected = block.copy(
                    status = BlockStatus.REJECTED,
                    output = "Command execution rejected by user.",
                    exitCode = 126,
                    finishedAtMs = System.currentTimeMillis()
                )
                onUpdate(rejected)
                return rejected
            }
        }

        onUpdate(block.copy(status = BlockStatus.RUNNING, output = ""))
        val result = shellExecutor.execute(
            command = cmd,
            workspaceDir = workspaceDir,
            settings = settings,
            onOutputChunk = { chunk ->
                onUpdate(block.copy(status = BlockStatus.RUNNING, output = chunk))
            }
        )

        val finalBlock = block.copy(
            status = if (result.exitCode == 0) BlockStatus.COMPLETED else BlockStatus.FAILED,
            output = result.output,
            exitCode = result.exitCode,
            finishedAtMs = System.currentTimeMillis()
        )
        onUpdate(finalBlock)
        return finalBlock
    }

    private suspend fun awaitApproval(
        block: AgentBlock,
        onUpdate: (AgentBlock) -> Unit
    ): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        pendingApprovals[block.id] = deferred
        onUpdate(block.copy(status = BlockStatus.AWAITING_APPROVAL))
        return deferred.await()
    }
}
