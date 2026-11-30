package com.wusper.code.core.agent

import com.wusper.code.core.llm.LlmClient
import com.wusper.code.core.llm.LlmMessage
import com.wusper.code.core.parser.AgentStreamParser
import com.wusper.code.core.shell.EmbeddedPythonRunner
import com.wusper.code.core.shell.LinuxShellExecutor
import com.wusper.code.core.shell.ShellSafetyClassifier
import com.wusper.code.core.tools.GitHubAgentClient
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
 * - Real-time streaming XML tag parsing
 * - Independent temporary AI Security Reviewer for AUTO_REVIEW permission mode
 * - Immediate & reliable mid-run user injection / steering (continues even after <done>)
 * - Continuous checkpoint callback so switching sessions never loses history
 */
class AgentEngine(
    private val llmClient: LlmClient = LlmClient(),
    private val shellExecutor: LinuxShellExecutor = LinuxShellExecutor(),
    private val toolExecutor: ToolExecutor = ToolExecutor(),
    private val githubClient: GitHubAgentClient = GitHubAgentClient(),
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

    private fun drainInjectionsInto(history: MutableList<ChatMessage>): Boolean {
        var added = false
        while (true) {
            val injected = injectedQueue.poll() ?: break
            if (history.none { it.id == injected.id }) {
                history.add(injected)
            }
            added = true
        }
        return added
    }

    suspend fun runAgentLoop(
        initialHistory: List<ChatMessage>,
        settingsProvider: () -> AppSettings,
        workspaceDir: File,
        depth: Int = 0,
        onHistoryUpdated: (List<ChatMessage>) -> Unit,
        onPersistCheckpoint: (List<ChatMessage>) -> Unit = {}
    ): List<ChatMessage> {
        val history = initialHistory.toMutableList()
        val initialSettings = settingsProvider()
        val envDiag = runCatching { shellExecutor.inspectEnvironment(workspaceDir, initialSettings) }.getOrDefault("")
        val maxSteps = initialSettings.maxAgentSteps.coerceIn(1, 500)
        val activeSessionEnv = linkedMapOf<String, String>()

        for (step in 1..maxSteps) {
            currentCoroutineContext().ensureActive()

            if (drainInjectionsInto(history)) {
                onHistoryUpdated(history.toList())
                onPersistCheckpoint(history.toList())
            }

            val settings = settingsProvider()
            val systemPrompt = contextBuilder.buildSystemPrompt(
                settings = settings,
                workspaceDir = workspaceDir,
                envDiagnostics = envDiag,
                isSubagent = depth > 0
            )
            val llmMessages = contextBuilder.buildConversationMessages(systemPrompt, history, settings)

            val parser = AgentStreamParser()
            val modelToUse = if (depth > 0 && settings.subagentModelOverride.isNotBlank()) {
                settings.subagentModelOverride
            } else settings.selectedModel

            val assistantMsg = ChatMessage(
                role = MessageRole.ASSISTANT,
                modelUsed = modelToUse
            )
            history.add(assistantMsg)
            val assistantIndex = history.lastIndex
            onHistoryUpdated(history.toList())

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
                onPersistCheckpoint(history.toList())
                break
            }

            val parsedBlocks = parser.currentBlocks().toMutableList()
            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList(), hasDone = parser.hasDone)
            onHistoryUpdated(history.toList())
            onPersistCheckpoint(history.toList())

            val toolFeedbackParts = mutableListOf<String>()
            var executedAnyAction = false

            for (i in parsedBlocks.indices) {
                currentCoroutineContext().ensureActive()
                val block = parsedBlocks[i]
                when (block.type) {
                    BlockType.PYTHON -> {
                        executedAnyAction = true
                        val curSettings = settingsProvider()
                        val approved = if (curSettings.permissionLevel == PermissionLevel.ALWAYS_REVIEW) {
                            awaitApproval(block, "Execute embedded Python 3.11 code") { b ->
                                parsedBlocks[i] = b
                                history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                onHistoryUpdated(history.toList())
                            }
                        } else true

                        if (!approved) {
                            parsedBlocks[i] = block.copy(status = BlockStatus.REJECTED, output = "User rejected Python execution.")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"python\" ok=\"false\">User rejected Python execution.</tool_result>")
                        } else {
                            parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING, output = "Running Python 3.11...")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            val res = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                EmbeddedPythonRunner.executeCode(block.content, workspaceDir, activeSessionEnv.toMap())
                            }
                            val safeOut = if (curSettings.redactSecretsFromToolOutput) redactSecrets(res.output) else res.output
                            parsedBlocks[i] = block.copy(
                                status = if (res.exitCode == 0) BlockStatus.COMPLETED else BlockStatus.FAILED,
                                output = safeOut,
                                exitCode = res.exitCode,
                                finishedAtMs = System.currentTimeMillis()
                            )
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"python\" exit_code=\"${res.exitCode}\">\n$safeOut\n</tool_result>")
                        }
                    }

                    BlockType.RUN -> {
                        executedAnyAction = true
                        val updated = handleRunBlock(
                            block = block,
                            workspaceDir = workspaceDir,
                            settings = settingsProvider(),
                            extraEnv = activeSessionEnv.toMap(),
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
                        val approved = checkMutationApproval(
                            block = block,
                            actionSummary = "WRITE file '$path' (${block.content.length} chars)",
                            workspaceDir = workspaceDir,
                            settings = curSettings
                        ) { b ->
                            parsedBlocks[i] = b
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                        }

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
                        val approved = checkMutationApproval(
                            block = block,
                            actionSummary = "EDIT file '$path'",
                            workspaceDir = workspaceDir,
                            settings = curSettings
                        ) { b ->
                            parsedBlocks[i] = b
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                        }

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

                    BlockType.ENV -> {
                        executedAnyAction = true
                        val reqName = block.content.trim()
                        val card = settingsProvider().envCards.firstOrNull { it.name.trim().equals(reqName, ignoreCase = true) }
                        if (card == null) {
                            val avail = settingsProvider().envCards.joinToString(", ") { it.name }.ifBlank { "none" }
                            val msg = "ENV card '$reqName' not found. Available: $avail"
                            parsedBlocks[i] = block.copy(status = BlockStatus.FAILED, output = msg, finishedAtMs = System.currentTimeMillis())
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"env\" name=\"$reqName\" ok=\"false\">$msg</tool_result>")
                        } else {
                            val loadedKeys = mutableListOf<String>()
                            card.content.lines().forEach { rawLine ->
                                val line = rawLine.trim().removePrefix("export ").trim()
                                if (line.isNotEmpty() && !line.startsWith("#")) {
                                    val eq = line.indexOf('=')
                                    if (eq > 0) {
                                        val k = line.substring(0, eq).trim()
                                        var v = line.substring(eq + 1).trim()
                                        if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                                            if (v.length >= 2) v = v.substring(1, v.length - 1)
                                        }
                                        if (k.isNotEmpty()) {
                                            activeSessionEnv[k] = v
                                            loadedKeys.add(k)
                                        }
                                    }
                                }
                            }
                            val msg = "Loaded ENV card '${card.name}' (${loadedKeys.size} keys): ${loadedKeys.joinToString(", ")}"
                            parsedBlocks[i] = block.copy(status = BlockStatus.COMPLETED, output = msg, finishedAtMs = System.currentTimeMillis())
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"env\" name=\"${card.name}\" ok=\"true\">$msg</tool_result>")
                        }
                    }

                    BlockType.GITHUB -> {
                        executedAnyAction = true
                        val actionAttr = block.attributes["action"].orEmpty()
                        val inferredAction = actionAttr.ifBlank { block.content.trim().split(Regex("\\s+"), limit = 2).firstOrNull().orEmpty() }
                        val curSettings = settingsProvider()
                        val approved = if (githubClient.isMutatingAction(inferredAction) && curSettings.permissionLevel == PermissionLevel.ALWAYS_REVIEW) {
                            awaitApproval(block, "GitHub mutating action: $inferredAction") { b ->
                                parsedBlocks[i] = b
                                history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                                onHistoryUpdated(history.toList())
                            }
                        } else true

                        if (!approved) {
                            parsedBlocks[i] = block.copy(status = BlockStatus.REJECTED, output = "User rejected GitHub action.")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"github\" ok=\"false\">User rejected GitHub action.</tool_result>")
                        } else {
                            parsedBlocks[i] = block.copy(status = BlockStatus.RUNNING, output = "Running GitHub: $inferredAction...")
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            val res = githubClient.execute(actionAttr, block.content, workspaceDir, curSettings)
                            val safeOut = if (curSettings.redactSecretsFromToolOutput) redactSecrets(res.output) else res.output
                            parsedBlocks[i] = block.copy(
                                status = if (res.ok) BlockStatus.COMPLETED else BlockStatus.FAILED,
                                output = safeOut,
                                finishedAtMs = System.currentTimeMillis()
                            )
                            history[assistantIndex] = history[assistantIndex].copy(blocks = parsedBlocks.toList())
                            onHistoryUpdated(history.toList())
                            toolFeedbackParts.add("<tool_result type=\"github\" action=\"$inferredAction\" ok=\"${res.ok}\">\n$safeOut\n</tool_result>")
                        }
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

                            val childEngine = AgentEngine(llmClient, shellExecutor, toolExecutor, githubClient, contextBuilder)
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
                        onPersistCheckpoint(history.toList())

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

            // Persist after executing all blocks in this turn
            onPersistCheckpoint(history.toList())

            // Append tool results before checking injections / done
            if (toolFeedbackParts.isNotEmpty()) {
                history.add(
                    ChatMessage(
                        role = MessageRole.SYSTEM_TOOL,
                        text = toolFeedbackParts.joinToString("\n\n")
                    )
                )
                onHistoryUpdated(history.toList())
                onPersistCheckpoint(history.toList())
            }

            // If user injected supplemental instructions mid-run, ALWAYS continue so the agent responds & acts on them!
            if (drainInjectionsInto(history)) {
                onHistoryUpdated(history.toList())
                onPersistCheckpoint(history.toList())
                continue
            }

            if (parser.hasDone) {
                break
            }

            if (toolFeedbackParts.isNotEmpty()) {
                continue
            }

            if (!executedAnyAction && settingsProvider().autoContinueWithoutDone) {
                history.add(
                    ChatMessage(
                        role = MessageRole.SYSTEM_TOOL,
                        text = "<system_continue>You have not emitted <done></done>. Continue executing the next step, or emit <done></done> if finished.</system_continue>"
                    )
                )
                onHistoryUpdated(history.toList())
            } else if (!executedAnyAction) {
                break
            }
        }

        return history.toList()
    }

    private suspend fun checkMutationApproval(
        block: AgentBlock,
        actionSummary: String,
        workspaceDir: File,
        settings: AppSettings,
        onUpdate: (AgentBlock) -> Unit
    ): Boolean = when (settings.permissionLevel) {
        PermissionLevel.ALWAYS_REVIEW -> awaitApproval(block, null, onUpdate)
        PermissionLevel.AUTO_REVIEW -> {
            onUpdate(block.copy(status = BlockStatus.RUNNING, output = "[AI Reviewer] Auditing operation..."))
            val (approved, reason) = reviewWithIndependentAi(actionSummary, workspaceDir.absolutePath, settings)
            if (approved) true
            else awaitApproval(block, "[AI Reviewer] $reason", onUpdate)
        }
        PermissionLevel.WORKSPACE_FULL, PermissionLevel.FULL_ACCESS -> true
    }

    private suspend fun handleRunBlock(
        block: AgentBlock,
        workspaceDir: File,
        settings: AppSettings,
        extraEnv: Map<String, String> = emptyMap(),
        onUpdate: (AgentBlock) -> Unit
    ): AgentBlock {
        val cmd = block.content.trim()

        // Check hard blacklist
        val blacklist = settings.blockedCommandsBlacklist
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        if (blacklist.any { cmd.lowercase().contains(it) }) {
            val blocked = block.copy(
                status = BlockStatus.REJECTED,
                output = "Blocked by dangerous commands blacklist.",
                exitCode = 126,
                finishedAtMs = System.currentTimeMillis()
            )
            onUpdate(blocked)
            return blocked
        }

        val approved = when (settings.permissionLevel) {
            PermissionLevel.ALWAYS_REVIEW -> awaitApproval(block, null, onUpdate)
            PermissionLevel.AUTO_REVIEW -> {
                // Spawn a temporary, completely independent AI reviewer to audit this command!
                onUpdate(block.copy(status = BlockStatus.RUNNING, output = "[AI Reviewer] Auditing command..."))
                val (aiApproved, reason) = reviewWithIndependentAi("RUN shell command: $cmd", workspaceDir.absolutePath, settings)
                if (aiApproved) {
                    true
                } else {
                    awaitApproval(block, "[AI Reviewer] $reason", onUpdate)
                }
            }
            PermissionLevel.WORKSPACE_FULL -> {
                if (ShellSafetyClassifier.attemptsWorkspaceEscape(cmd, workspaceDir.absolutePath)) {
                    awaitApproval(block, "Command references a path outside the workspace.", onUpdate)
                } else true
            }
            PermissionLevel.FULL_ACCESS -> true
        }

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

        onUpdate(block.copy(status = BlockStatus.RUNNING, output = ""))
        val result = shellExecutor.execute(
            command = cmd,
            workspaceDir = workspaceDir,
            settings = settings,
            extraEnv = extraEnv,
            onOutputChunk = { chunk ->
                onUpdate(block.copy(status = BlockStatus.RUNNING, output = chunk))
            }
        )

        val finalOutput = if (settings.redactSecretsFromToolOutput) {
            redactSecrets(result.output)
        } else result.output

        val finalBlock = block.copy(
            status = if (result.exitCode == 0) BlockStatus.COMPLETED else BlockStatus.FAILED,
            output = finalOutput,
            exitCode = result.exitCode,
            finishedAtMs = System.currentTimeMillis()
        )
        onUpdate(finalBlock)
        return finalBlock
    }

    /**
     * Spawns a temporary, isolated, independent AI reviewer call with zero conversation history
     * to audit a single command/action for safety before execution.
     */
    private suspend fun reviewWithIndependentAi(
        actionDescription: String,
        workspacePath: String,
        settings: AppSettings
    ): Pair<Boolean, String> {
        val reviewerSystem = """
            You are an independent, strict Android/Linux security command auditor.
            You have NO access to prior chat history and must judge ONLY the single proposed action below.
            Active workspace: $workspacePath
            Rules:
            - Output EXACTLY one line starting with either:
              APPROVE: <short reason>
              or
              REVIEW: <short reason why human approval is needed>
            - APPROVE safe development, inspection, build, test, or file creation/editing inside the active workspace.
            - Require REVIEW for destructive deletes (rm -rf), paths escaping the workspace, modifying system files, credential exfiltration, or suspicious piped shell downloads (curl | sh).
        """.trimIndent()

        val reviewerModel = settings.autoReviewerModelOverride.ifBlank { settings.selectedModel }
        val reviewerSettings = settings.copy(
            thinkingEffort = ThinkingEffort.OFF,
            temperature = 0.0f,
            maxOutputTokens = 160,
            requestTimeoutSeconds = 30
        )
        val sb = StringBuilder()
        val res = llmClient.streamChat(
            settings = reviewerSettings,
            modelOverride = reviewerModel,
            messages = listOf(
                LlmMessage("system", reviewerSystem),
                LlmMessage("user", actionDescription)
            ),
            onReasoningDelta = {},
            onContentDelta = { sb.append(it) }
        )

        if (res.isFailure) {
            return false to "AI Reviewer unavailable (${res.exceptionOrNull()?.message ?: "error"}); manual approval required."
        }
        val verdict = sb.toString().trim()
        return if (verdict.uppercase().startsWith("APPROVE")) {
            true to verdict.removePrefix("APPROVE:").trim()
        } else {
            false to verdict.ifBlank { "Manual review requested." }
        }
    }

    private fun redactSecrets(text: String): String {
        return text
            .replace(Regex("""ghp_[A-Za-z0-9_]{20,}"""), "[REDACTED_GITHUB_PAT]")
            .replace(Regex("""sk-[A-Za-z0-9_\-]{20,}"""), "[REDACTED_API_KEY]")
            .replace(Regex("""(?i)Bearer\s+[A-Za-z0-9._\-]{20,}"""), "Bearer [REDACTED_TOKEN]")
    }

    private suspend fun awaitApproval(
        block: AgentBlock,
        note: String?,
        onUpdate: (AgentBlock) -> Unit
    ): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        pendingApprovals[block.id] = deferred
        onUpdate(
            block.copy(
                status = BlockStatus.AWAITING_APPROVAL,
                output = note ?: block.output
            )
        )
        return deferred.await()
    }
}
