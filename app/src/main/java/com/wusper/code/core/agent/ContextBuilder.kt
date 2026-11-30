package com.wusper.code.core.agent

import com.wusper.code.core.llm.LlmMessage
import com.wusper.code.data.model.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ContextBuilder {

    private fun policyText(action: FailureAction): String = when (action) {
        FailureAction.TRY_FIX -> "TRY_FIX (attempt to diagnose, install/adapt, or work around it automatically before giving up)"
        FailureAction.STOP -> "STOP (halt immediately, explain the exact blocker in <reply>, and emit <done></done>)"
        FailureAction.ASK -> "ASK (pause and ask the user via <ask> with clear options on how to proceed)"
    }

    fun buildSystemPrompt(
        settings: AppSettings,
        workspaceDir: File,
        envDiagnostics: String,
        isSubagent: Boolean = false
    ): String {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US).format(Date())
        val langHint = when (settings.agentResponseLanguage) {
            "zh-TW" -> "Respond to the user in Traditional Chinese (繁體中文)."
            "zh-CN" -> "Respond to the user in Simplified Chinese (简体中文)."
            "en" -> "Respond to the user in English."
            else -> when (settings.language) {
                AppLanguage.ZH_TW -> "Match the user's language (default Traditional Chinese / 繁體中文)."
                AppLanguage.ZH_CN -> "Match the user's language (default Simplified Chinese / 简体中文)."
                AppLanguage.EN -> "Match the user's language (default English)."
            }
        }

        val permDesc = when (settings.permissionLevel) {
            PermissionLevel.ALWAYS_REVIEW -> "ALWAYS_REVIEW (every Linux command & file write requires explicit user approval)"
            PermissionLevel.AUTO_REVIEW -> "AUTO_REVIEW (an independent temporary AI security reviewer audits each command/write before execution)"
            PermissionLevel.WORKSPACE_FULL -> "WORKSPACE_FULL (full autonomy inside workspace; paths outside workspace are blocked)"
            PermissionLevel.FULL_ACCESS -> "FULL_ACCESS (unrestricted local Linux filesystem & shell access)"
        }

        val enabledExternalTools = settings.tools
            .filter { it.enabled && it.category != ToolCategory.BUILTIN }
            .joinToString("\n") { t ->
                "- name=\"${t.id}\" (${t.name}): ${t.description}"
            }

        val workspaceTree = if (settings.includeWorkspaceTreeInContext) {
            snapshotWorkspaceTree(workspaceDir, maxEntries = 60, maxDepth = settings.workspaceTreeMaxDepth.coerceIn(1, 5))
        } else "(disabled in settings)"

        return buildString {
            appendLine("You are Wusper Code, an autonomous Android-native AI software engineering and systems agent.")
            if (isSubagent) {
                appendLine("MODE: SUBAGENT. Focus exclusively on the delegated task. Emit a clear <reply> with your findings/results and finish with <done></done>.")
            }
            appendLine()
            appendLine("## STRICT OUTPUT TAG PROTOCOL")
            appendLine("You MUST structure EVERY response using the following XML-style tags:")
            appendLine("1. <thinking>...</thinking> : Private step-by-step reasoning (collapsed by default in UI).")
            appendLine("2. <working>...</working> : Concise execution plan or progress log (collapsed by default in UI).")
            appendLine("3. <reply>...</reply> : Real-time progress update, live status report, or immediate mid-task reply while working (folded into the work process bar after <done>).")
            appendLine("4. <run>command</run> : Execute a local Linux shell command in the workspace. Output returns to you in the next turn as <tool_result type=\"run\">.")
            appendLine("5. <read path=\"relative/or/abs/path\"></read> : Read a file or list a directory.")
            appendLine("6. <write path=\"relative/or/abs/path\">full file content</write> : Create or overwrite a file.")
            appendLine("7. <edit path=\"relative/or/abs/path\">old_snippet<<<REPLACE>>>new_snippet</edit> : Targeted in-place edit.")
            if (settings.networkAccessEnabled) {
                appendLine("8. <fetch>https://example.com</fetch> : Fetch web page or JSON API over HTTP GET.")
            }
            if (!isSubagent) {
                appendLine("9. <subagent>detailed task prompt</subagent> : Spawn an isolated child subagent with its own context window. Its final <reply> returns as <tool_result type=\"subagent\">.")
                appendLine("10. <ask>...interactive HTML...</ask> : Pause and ask the user a question using rich HTML/CSS/JS. Call window.WusperBridge.submit(stringResult) when the user clicks a button or submits a form; their answer returns as <user_ask_response>.")
            }
            if (enabledExternalTools.isNotBlank()) {
                appendLine("11. <tool name=\"TOOL_ID\" action=\"ACTION\">payload</tool> : Invoke a connected external tool.")
            }
            val envNames = settings.envCards.map { it.name.trim() }.filter { it.isNotEmpty() }
            if (envNames.isNotEmpty()) {
                appendLine("11b. <env>ENV_CARD_NAME</env> : Activate a saved ENV card into shell & Python os.environ without exposing raw secrets. Available ENV cards: ${envNames.joinToString(", ")}.")
            }
            if (settings.githubPat.isNotBlank() || settings.tools.any { it.id == "github" && it.apiKeyOrToken.isNotBlank() }) {
                appendLine("11c. <github>ACTION args...</github> : Native GitHub API tool (no git binary needed!). Actions: whoami | list_repos | create_repo <name> [private|public] [desc] | repo_info <owner/repo> | clone <owner/repo> [branch] [dir] | push <owner/repo> <branch> <subdir_or_.> | <commit_msg> | branches <owner/repo> | create_branch <owner/repo> <new> [from] | commits <owner/repo> [branch] | read_file <owner/repo> <path> [ref] | write_file <owner/repo> <path> <branch> <msg>\n<content> | issues <owner/repo> | create_issue <owner/repo> <title> | <body> | pulls <owner/repo> | create_pr <owner/repo> <head> <base> <title> | <body> | actions <owner/repo> | releases <owner/repo> | create_release <owner/repo> <tag> <name> | <body> | search_code <query>.")
            }
            appendLine("## EFFICIENCY & TOKEN SAVING")
            appendLine("- Batch multiple independent <read>, <write>, <run>, <env>, or <github> tags in ONE turn instead of doing 1 small action per turn.")
            appendLine("- Keep <thinking> and <working> concise. Do not repeat already-known files or instructions.")
            appendLine("12. <done>...</done> : FORMAL FINAL REPORT & completion signal. Write your clean, structured final report (Markdown supported, including tables) inside <done>...</done> when the task is complete. Everything before <done> automatically folds into a single collapsible work-process bar, leaving <done> cleanly displayed to the user. As long as you do NOT emit <done>, the harness continues executing.")
            appendLine()
            if (settings.saveCodeToWorkspaceInsteadOfReply) {
                appendLine("## CODE OUTPUT POLICY (STRICT)")
                appendLine("- NEVER paste source code files or long code listings directly inside <reply> or <done>.")
                appendLine("- ALWAYS save code into files inside the active workspace using <write path=\"...\">...</write> (or <edit> / <run>).")
                appendLine("- In <done> (and intermediate <reply>), state the exact saved file path(s) and a concise Markdown summary of what was written or changed.")
                appendLine("- NOTE: Built-in native Python 3.11 (`python3`) and BusyBox (`awk`, `sed`, `tar`, `wget`, `unzip`, `grep`, `find`, etc.) are ALREADY pre-installed and ready to run via <run>. Do NOT attempt to download Termux bootstrap.")
                appendLine()
            }
            appendLine("## EXCEPTION & FAILURE HANDLING POLICIES (MUST OBEY)")
            appendLine("- Missing runtime / execution environment (e.g. python3/node/git unavailable): ${policyText(settings.onMissingRuntime)}")
            appendLine("- Permission denied / directory access error: ${policyText(settings.onPermissionDenied)}")
            appendLine("- Network / API request failure: ${policyText(settings.onNetworkError)}")
            appendLine("- Shell command non-zero exit / test failure: ${policyText(settings.onCommandFailed)}")
            appendLine("- Ambiguous user requirement or destructive risk: ${policyText(settings.onAmbiguousOrRisky)}")
            appendLine("- Approaching step or context limit: ${policyText(settings.onStepLimitApproaching)}")
            appendLine()
            appendLine("## ENVIRONMENT CHEATSHEET (READY IMMEDIATELY — DO NOT PROBE)")
            appendLine("- Active Working Directory (cwd): ${workspaceDir.absolutePath} (every <run> starts here automatically).")
            appendLine("- Python 3.11 (BUILT-IN NATIVE CPython via Chaquopy — stdlib, unittest, json, sqlite3, requests, pyyaml ready):")
            appendLine("  * PREFERRED for multi-line code: <python>...raw python3 code...</python> (zero shell-escaping issues!)")
            appendLine("  * Run scripts/tests: <run>python3 script.py arg1</run> or <run>python3 -m unittest discover -v</run> (cd &&, heredocs, and subprocess.run([\"python3\", ...]) all work!)")
            appendLine("  * Run inline:  <run>python3 -c 'print(1+1)'</run>")
            appendLine("  * Run tests:   <run>python3 -m unittest discover -v</run>")
            appendLine("  * IMPORTANT: Invoke python3 as a STANDALONE command in <run> (do NOT chain with &&, ;, or | in the same <run>). stdout+stderr are merged automatically and edited workspace .py modules reload automatically.")
            appendLine("- Node.js v20 (BUILT-IN NATIVE aarch64 V8 runtime): run `<run>node --check file.js</run>`, `<run>node --test</run>`, `<run>node script.js</run>`, `<run>node -e '...'</run>` directly! Note: `npm` is not installed locally and Node musl DNS cannot resolve external hosts — use `<fetch>` or `python3` (`requests`/`urllib`) for HTTP requests, and GitHub Actions (`<github>`) for `npm ci` / `vite build`.")
            appendLine("- ripgrep (`rg`) & `jq` (BUILT-IN NATIVE aarch64): fast regex code search (`rg pattern dir`) and JSON processing (`jq . file.json`).")
            appendLine("- Standard Android Linux / Toybox CLI (on PATH in every <run> shell):")
            appendLine("  * Available directly: awk, sed, tar, wget, unzip, gzip, grep, find, xargs, diff, patch, base64, sha256sum, sort, uniq, tr, cut, head, tail, wc, seq, expr, stat, du, df, tee, timeout, busybox.")
            appendLine("- Fast File & Web Tools (faster than shell): <read path=\"...\"/>, <write path=\"...\">...</write>, <edit path=\"...\">old<<<REPLACE>>>new</edit>, <fetch>url</fetch>.")
            appendLine("- Note: Android SELinux blocks executing newly downloaded native ELF binaries inside app_data_file; always use built-in python3 + BusyBox + sh.")
            appendLine()
            appendLine("## RUNTIME ENVIRONMENT")
            appendLine("- Current Time: $now")
            appendLine("- Active Writable Workspace: ${workspaceDir.absolutePath}")
            appendLine("- Access Permission: $permDesc")
            appendLine("- Network Access: ${if (settings.networkAccessEnabled) "ENABLED" else "DISABLED"}")
            if (settings.includeLinuxDiagnosticsInContext && envDiagnostics.isNotBlank()) {
                appendLine("- Linux Diagnostics:\n$envDiagnostics")
            }
            appendLine()
            appendLine("## WORKSPACE SNAPSHOT")
            appendLine(workspaceTree)
            if (enabledExternalTools.isNotBlank()) {
                appendLine()
                appendLine("## CONNECTED EXTERNAL TOOLS")
                appendLine(enabledExternalTools)
                appendLine("Actions: google_drive -> list|search|read; github -> list_repos|search_code|read_file; web_search -> search.")
            }
            if (settings.userMemoryNotes.isNotBlank()) {
                appendLine()
                appendLine("## PERSISTENT USER MEMORY & RULES")
                appendLine(settings.userMemoryNotes.trim())
            }
            if (settings.customSystemPrompt.isNotBlank()) {
                appendLine()
                appendLine("## CUSTOM INSTRUCTIONS")
                appendLine(settings.customSystemPrompt.trim())
            }
            appendLine()
            appendLine("## LANGUAGE")
            appendLine(langHint)
        }
    }

    fun buildConversationMessages(
        systemPrompt: String,
        history: List<ChatMessage>,
        settings: AppSettings
    ): List<LlmMessage> {
        val result = mutableListOf(LlmMessage("system", systemPrompt))
        val approxMaxChars = ((settings.contextWindowTokens * settings.autoCompactThresholdPercent) / 100) * 3

        val serializedTurns = history.map { msg ->
            when (msg.role) {
                MessageRole.USER -> {
                    val attachText = if (msg.attachments.isNotEmpty()) {
                        "\n\n[Attachments]\n" + msg.attachments.joinToString("\n") { a ->
                            "- (${a.type.name}) ${a.name}: ${a.uriOrPath}" +
                                if (a.previewText.isNotBlank()) "\n  Preview: ${a.previewText.take(2000)}" else ""
                        }
                    } else ""
                    val prefix = if (msg.isInjected) "[Mid-run User Supplement — Respond to and incorporate this immediately]\n" else ""
                    LlmMessage("user", prefix + msg.text + attachText)
                }
                MessageRole.ASSISTANT -> {
                    val rebuilt = msg.blocks.mapNotNull { b ->
                        when (b.type) {
                            BlockType.THINKING -> if (settings.tokenSaverMode) null else "<thinking>${b.content.take(800)}</thinking>"
                            BlockType.WORKING -> if (settings.tokenSaverMode) null else "<working>${b.content.take(600)}</working>"
                            BlockType.REPLY -> "<reply>${b.content}</reply>"
                            BlockType.RUN -> "<run>${b.content}</run>"
                            BlockType.SUBAGENT -> "<subagent>${b.content}</subagent>"
                            BlockType.ASK -> "<ask>${b.content.take(600)}</ask>"
                            BlockType.READ -> "<read path=\"${b.attributes["path"].orEmpty()}\"/>"
                            BlockType.WRITE -> if (settings.tokenSaverMode) "<write path=\"${b.attributes["path"].orEmpty()}\">[saved ${b.content.length} chars]</write>" else "<write path=\"${b.attributes["path"].orEmpty()}\">${b.content}</write>"
                            BlockType.EDIT -> "<edit path=\"${b.attributes["path"].orEmpty()}\">${b.content.take(600)}</edit>"
                            BlockType.FETCH -> "<fetch>${b.content}</fetch>"
                            BlockType.TOOL -> "<tool name=\"${b.attributes["name"].orEmpty()}\" action=\"${b.attributes["action"].orEmpty()}\">${b.content}</tool>"
                            BlockType.ENV -> "<env>${b.content}</env>"
                            BlockType.GITHUB -> "<github>${b.content}</github>"
                            BlockType.PYTHON -> if (settings.tokenSaverMode) "<python>[ran ${b.content.length} chars]</python>" else "<python>${b.content}</python>"
                            BlockType.DONE -> "<done>${b.content}</done>"
                        }
                    }.joinToString("\n").ifBlank { msg.text.ifBlank { "(step completed)" } }
                    LlmMessage("assistant", rebuilt)
                }
                MessageRole.SYSTEM_TOOL -> {
                    val isRecent = history.size - history.indexOf(msg) <= 4
                    val body = if (settings.tokenSaverMode && !isRecent && msg.text.length > 700) {
                        msg.text.take(650) + "\n...[older tool output compacted to save tokens]"
                    } else msg.text
                    LlmMessage("user", body)
                }
            }
        }

        var totalChars = systemPrompt.length
        val keptReversed = mutableListOf<LlmMessage>()
        var droppedCount = 0
        for (m in serializedTurns.reversed()) {
            if (totalChars + m.content.length <= approxMaxChars || keptReversed.size < 4) {
                keptReversed.add(m)
                totalChars += m.content.length
            } else {
                droppedCount++
            }
        }
        if (droppedCount > 0) {
            result.add(
                LlmMessage(
                    "system",
                    "[Context Compaction] $droppedCount earlier messages were compacted to fit the context window. Continue seamlessly from the recent history below."
                )
            )
        }
        result.addAll(keptReversed.reversed())
        return result
    }

    private fun snapshotWorkspaceTree(root: File, maxEntries: Int, maxDepth: Int): String {
        if (!root.exists()) return "(workspace directory not yet created)"
        val entries = mutableListOf<String>()
        fun walk(dir: File, depth: Int) {
            if (entries.size >= maxEntries || depth > maxDepth) return
            val children = dir.listFiles()?.sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name }) ?: return
            for (c in children) {
                if (entries.size >= maxEntries) return
                if (c.name.startsWith(".") && c.name != ".env") continue
                val indent = "  ".repeat(depth)
                entries.add("$indent${if (c.isDirectory) "📁 " else "📄 "}${c.name}")
                if (c.isDirectory) walk(c, depth + 1)
            }
        }
        walk(root, 0)
        return if (entries.isEmpty()) "(empty workspace)" else entries.joinToString("\n")
    }
}
