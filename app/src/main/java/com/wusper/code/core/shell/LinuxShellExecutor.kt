package com.wusper.code.core.shell

import com.wusper.code.WusperApp
import com.wusper.code.data.model.AppSettings
import com.wusper.code.data.model.PermissionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

data class ShellExecutionResult(
    val exitCode: Int,
    val output: String,
    val timedOut: Boolean = false,
    val blockedReason: String? = null
)

object ShellSafetyClassifier {

    private val dangerousTokens = listOf(
        "rm ", "rm\t", "rmdir", "mv ", "cp ", "dd ", "mkfs", "chmod", "chown",
        "kill", "pkill", "reboot", "shutdown", "su ", "sudo", ">", ">>",
        "tee ", "sed -i", "git push", "git reset --hard", "curl ", "wget ", "nc "
    )

    private val escapePatterns = listOf(
        Regex("""(^|\s)\.\.(/|\s|$)"""),
        Regex("""~/""")
    )

    private val sensitiveRoots = listOf(
        "/sdcard", "/storage", "/data/data", "/data/user", "/etc", "/proc", "/sys"
    )

    fun attemptsWorkspaceEscape(command: String, workspaceDirPath: String, nativeLibDirPath: String = ""): Boolean {
        val trimmed = command.trim()
        if (escapePatterns.any { it.containsMatchIn(trimmed) }) {
            return true
        }
        val wsPrefix = workspaceDirPath.trimEnd('/')
        val nativeLibPrefix = nativeLibDirPath.trimEnd('/')
        val allowedPrefixes = listOfNotNull(
            wsPrefix.takeIf { it.isNotEmpty() },
            nativeLibPrefix.takeIf { it.isNotEmpty() },
            "/system/bin",
            "/system/xbin",
            "/bin",
            "/usr/bin",
            "/dev/null",
            "/tmp"
        )

        val absPathRegex = Regex("""(?<=^|\s|["'=])(/[a-zA-Z0-9._/\-]+)""")
        for (match in absPathRegex.findAll(trimmed)) {
            val path = match.groupValues[1]
            if (allowedPrefixes.any { prefix -> path == prefix || path.startsWith("$prefix/") }) {
                continue
            }
            if (sensitiveRoots.any { root -> path == root || path.startsWith("$root/") }) {
                return true
            }
        }
        return false
    }

    fun isSafeReadOnlyCommand(
        command: String,
        whitelistCsv: String,
        workspaceDirPath: String
    ): Boolean {
        val trimmed = command.trim()
        if (trimmed.isEmpty()) return false
        if (attemptsWorkspaceEscape(trimmed, workspaceDirPath)) return false
        if (trimmed.contains(";") || trimmed.contains("&&") || trimmed.contains("||") || trimmed.contains("`") || trimmed.contains("$(")) {
            return false
        }
        val lower = trimmed.lowercase()
        if (dangerousTokens.any { lower.contains(it) }) return false

        val whitelist = whitelistCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }

        return whitelist.any { allowed ->
            lower == allowed || lower.startsWith("$allowed ")
        }
    }

    fun requiresUserApproval(
        command: String,
        permissionLevel: PermissionLevel,
        whitelistCsv: String,
        workspaceDirPath: String
    ): Boolean = when (permissionLevel) {
        PermissionLevel.ALWAYS_REVIEW -> true
        PermissionLevel.AUTO_REVIEW -> !isSafeReadOnlyCommand(command, whitelistCsv, workspaceDirPath)
        PermissionLevel.WORKSPACE_FULL -> attemptsWorkspaceEscape(command, workspaceDirPath)
        PermissionLevel.FULL_ACCESS -> false
    }
}

class LinuxShellExecutor {

    private fun busyboxFile(): File? {
        val dir = WusperApp.nativeLibDirPath
        if (dir.isBlank()) return null
        val f = File(dir, "libbusybox.so")
        return if (f.exists() && f.canExecute()) f else null
    }

    /**
     * Smart Python router: handles standalone python3, heredocs (`python3 - << 'EOF'`),
     * `cd subdir && python3 ...`, inline `KEY=VAL python3 ...`, and `python3 a.py && python3 b.py`!
     */
    private fun tryRunAsEmbeddedPython(
        command: String,
        workspaceDir: File,
        extraEnv: Map<String, String>
    ): ShellExecutionResult? {
        if (!EmbeddedPythonRunner.isAvailable()) return null
        val trimmed = command.replace("\r\n", "\n").trim()

        // 1. Handle heredoc: `python3 - << 'EOF'\n...\nEOF` or `python3 << EOF\n...\nEOF`
        val heredocRegex = Regex("""^(?:cd\s+([^\s&;]+)\s*&&\s*)?(?:python3|python)\s*(?:-\s*)?<<-?\s*['"]?([A-Za-z0-9_]+)['"]?\s*\n([\s\S]*?)\n\2\s*$""")
        val hdMatch = heredocRegex.find(trimmed)
        if (hdMatch != null) {
            val sub = hdMatch.groupValues[1].trim('"', '\'')
            val workDir = if (sub.isNotBlank()) resolveSubDir(workspaceDir, sub) else workspaceDir
            return EmbeddedPythonRunner.executeCode(hdMatch.groupValues[3], workDir, extraEnv)
        }

        // 2. Reject pipes/redirects/subshells (except harmless 2>&1)
        val no2to1 = trimmed.replace("2>&1", "").replace("1>&2", "").trim()
        if (no2to1.contains(" | ") || no2to1.contains(" > ") || no2to1.contains(" >> ") || no2to1.contains("\n")) {
            return null
        }

        // 3. Support chained `cd dir && KEY=VAL python3 ... && python3 ...`
        val parts = no2to1.split(Regex("""\s*&&\s*""")).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return null

        var curDir = workspaceDir
        val inlineEnv = extraEnv.toMutableMap()
        val pyCommands = mutableListOf<Pair<File, String>>()

        for (part in parts) {
            if (part.startsWith("cd ")) {
                val target = part.removePrefix("cd ").trim().trim('"', '\'')
                curDir = resolveSubDir(curDir, target)
                continue
            }
            var rem = part
            val envPrefix = Regex("""^([A-Za-z_][A-Za-z0-9_]*)=("[^"]*"|'[^']*'|[^\s]+)\s+""")
            while (true) {
                val em = envPrefix.find(rem) ?: break
                inlineEnv[em.groupValues[1]] = em.groupValues[2].trim('"', '\'')
                rem = rem.substring(em.range.last + 1).trimStart()
            }
            if (rem == "python" || rem == "python3" || rem.startsWith("python ") || rem.startsWith("python3 ")) {
                pyCommands.add(curDir to rem)
            } else {
                // Contains a non-python shell command; let /system/bin/sh handle it
                return null
            }
        }

        if (pyCommands.isEmpty()) return null

        val combinedOut = StringBuilder()
        for ((dir, pyCmd) in pyCommands) {
            val res = EmbeddedPythonRunner.execute(pyCmd, dir, inlineEnv)
            if (combinedOut.isNotEmpty()) combinedOut.append("\n")
            combinedOut.append(res.output)
            if (res.exitCode != 0) {
                return ShellExecutionResult(exitCode = res.exitCode, output = combinedOut.toString())
            }
        }
        return ShellExecutionResult(exitCode = 0, output = combinedOut.toString())
    }

    private fun resolveSubDir(base: File, rel: String): File {
        val candidate = if (rel.startsWith("/")) File(rel) else File(base, rel)
        return if (candidate.exists() && candidate.isDirectory) candidate else base
    }

    private fun nativeBin(name: String): File? {
        val dir = WusperApp.nativeLibDirPath
        if (dir.isBlank()) return null
        val f = File(dir, name)
        return if (f.exists() && f.canExecute()) f else null
    }

    private fun buildBusyboxPreamble(bbPath: String): String {
        val nativeDir = WusperApp.nativeLibDirPath
        val ldMusl = nativeBin("libldmusl.so")?.absolutePath
        val nodeBin = nativeBin("libnode.so")?.absolutePath
        val jqBin = nativeBin("libjq.so")?.absolutePath
        val rgBin = nativeBin("librg.so")?.absolutePath

        val applets = listOf(
            "awk", "sed", "tar", "wget", "unzip", "gzip", "gunzip", "bzip2",
            "grep", "egrep", "fgrep", "find", "xargs", "diff", "patch",
            "base64", "sha256sum", "md5sum", "sort", "uniq", "tr", "cut",
            "head", "tail", "wc", "seq", "expr", "realpath", "dirname", "basename",
            "stat", "du", "df", "tee", "timeout"
        )
        return buildString {
            append("BUSYBOX=\"$bbPath\"; ")
            append("busybox() { \"\$BUSYBOX\" \"\$@\"; }; ")
            if (ldMusl != null && nodeBin != null) {
                append("node() { \"$ldMusl\" --library-path \"$nativeDir\" \"$nodeBin\" \"\$@\"; }; ")
            }
            if (ldMusl != null && jqBin != null) {
                append("jq() { \"$ldMusl\" --library-path \"$nativeDir\" \"$jqBin\" \"\$@\"; }; ")
            }
            if (ldMusl != null && rgBin != null) {
                append("rg() { \"$ldMusl\" --library-path \"$nativeDir\" \"$rgBin\" \"\$@\"; }; ")
            }
            append("python3() { echo '[Wusper] Use <python>...</python> or standalone <run>python3 ...</run> (do not pipe python3 inside sh).' >&2; return 127; }; ")
            append("python() { python3 \"\$@\"; }; ")
            for (ap in applets) {
                append("$ap() { \"\$BUSYBOX\" $ap \"\$@\"; }; ")
            }
        }
    }

    suspend fun execute(
        command: String,
        workspaceDir: File,
        settings: AppSettings,
        extraEnv: Map<String, String> = emptyMap(),
        onOutputChunk: (String) -> Unit = {}
    ): ShellExecutionResult = withContext(Dispatchers.IO) {
        if (!workspaceDir.exists()) workspaceDir.mkdirs()

        if (settings.permissionLevel != PermissionLevel.FULL_ACCESS &&
            ShellSafetyClassifier.attemptsWorkspaceEscape(command, workspaceDir.absolutePath, WusperApp.nativeLibDirPath)
        ) {
            return@withContext ShellExecutionResult(
                exitCode = 126,
                output = "Blocked: Command references a path outside the active workspace (${workspaceDir.absolutePath}). Switch to Full Access permission if intended.",
                blockedReason = "workspace_jail"
            )
        }

        if (!settings.networkAccessEnabled) {
            val netTokens = listOf("curl", "wget", "ping", "nc ", "ssh ", "scp ", "git clone", "git fetch", "git pull", "git push")
            if (netTokens.any { command.lowercase().contains(it) }) {
                return@withContext ShellExecutionResult(
                    exitCode = 126,
                    output = "Blocked: Network access is disabled in Wusper Code Settings.",
                    blockedReason = "network_disabled"
                )
            }
        }

        // Smart embedded Python 3.11 execution (handles standalone, cd &&, heredocs, KEY=VAL, chained &&)
        val pyResult = tryRunAsEmbeddedPython(command, workspaceDir, extraEnv)
        if (pyResult != null) {
            onOutputChunk(pyResult.output)
            return@withContext pyResult
        }

        val bb = busyboxFile()
        val preamble = if (bb != null) buildBusyboxPreamble(bb.absolutePath) else ""
        val shellBin = settings.shellBinaryPath.ifBlank { "/system/bin/sh" }
        val actualShell = if (File(shellBin).exists()) shellBin else "/system/bin/sh"

        val wrappedCommand = if (settings.permissionLevel != PermissionLevel.FULL_ACCESS) {
            "cd \"${workspaceDir.absolutePath}\" && $preamble $command"
        } else {
            "cd \"${workspaceDir.absolutePath}\"; $preamble $command"
        }

        try {
            val pb = ProcessBuilder(actualShell, "-c", wrappedCommand)
            pb.directory(workspaceDir)
            pb.redirectErrorStream(true)

            val env = pb.environment()
            env["HOME"] = workspaceDir.absolutePath
            env["PWD"] = workspaceDir.absolutePath
            env["WUSPER_WORKSPACE"] = workspaceDir.absolutePath
            env["TMPDIR"] = File(workspaceDir, ".tmp").apply { if (!exists()) mkdirs() }.absolutePath
            if (bb != null) {
                env["BUSYBOX"] = bb.absolutePath
            }
            if (settings.httpProxyUrl.isNotBlank()) {
                env["http_proxy"] = settings.httpProxyUrl.trim()
                env["https_proxy"] = settings.httpProxyUrl.trim()
            }
            settings.customEnvVarsRaw.lines().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val k = line.substring(0, idx).trim()
                    val v = line.substring(idx + 1).trim()
                    if (k.isNotEmpty()) env[k] = v
                }
            }
            extraEnv.forEach { (k, v) -> if (k.isNotBlank()) env[k] = v }

            val process = pb.start()
            val outputBuilder = StringBuilder()
            val maxChars = settings.maxCommandOutputChars.coerceIn(2000, 128_000)

            val readerThread = Thread {
                runCatching {
                    BufferedReader(InputStreamReader(process.inputStream, Charsets.UTF_8)).use { reader ->
                        val buffer = CharArray(1024)
                        var read: Int
                        while (reader.read(buffer).also { read = it } != -1) {
                            val chunk = String(buffer, 0, read)
                            if (outputBuilder.length < maxChars) {
                                val remaining = maxChars - outputBuilder.length
                                val slice = if (chunk.length > remaining) chunk.substring(0, remaining) else chunk
                                outputBuilder.append(slice)
                                onOutputChunk(outputBuilder.toString())
                            }
                        }
                    }
                }
            }
            readerThread.start()

            val timeoutSec = settings.commandTimeoutSeconds.coerceIn(10, 1800).toLong()
            val finished = process.waitFor(timeoutSec, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                readerThread.join(1000)
                val out = outputBuilder.toString() + "\n[Timed out after ${timeoutSec}s]"
                return@withContext ShellExecutionResult(exitCode = 124, output = out, timedOut = true)
            }

            readerThread.join(2000)
            val finalOutput = if (outputBuilder.length >= maxChars) {
                outputBuilder.toString() + "\n...[output truncated at $maxChars chars]"
            } else {
                outputBuilder.toString()
            }
            ShellExecutionResult(
                exitCode = process.exitValue(),
                output = finalOutput.ifBlank { "(no output)" }
            )
        } catch (e: Exception) {
            ShellExecutionResult(
                exitCode = 1,
                output = "Shell execution error: ${e.message}"
            )
        }
    }

    suspend fun inspectEnvironment(workspaceDir: File, settings: AppSettings): String = withContext(Dispatchers.IO) {
        val bb = busyboxFile()
        val pyStatus = if (EmbeddedPythonRunner.isAvailable()) {
            "READY — Built-in native CPython 3.11 (stdlib + requests + pyyaml + beautifulsoup4 + tabulate + python-dateutil + markdown)"
        } else {
            "unavailable"
        }
        val bbStatus = if (bb != null) {
            "READY — ${bb.absolutePath}"
        } else {
            "system /system/bin/sh + toybox"
        }
        val probe = """
            echo "OS: $(uname -srm 2>/dev/null || echo Android-Linux)"
            echo "WORKSPACE: ${workspaceDir.absolutePath}"
        """.trimIndent()
        val res = execute(
            command = probe,
            workspaceDir = workspaceDir,
            settings = settings.copy(permissionLevel = PermissionLevel.WORKSPACE_FULL, commandTimeoutSeconds = 10)
        )
        buildString {
            appendLine(res.output.trim())
            appendLine("PYTHON3: $pyStatus")
            appendLine("BUSYBOX: $bbStatus")
            appendLine("NODEJS: ${if (nativeBin("libnode.so") != null && nativeBin("libldmusl.so") != null) "READY — Built-in native Node.js v20 (`node script.js`, `node --check file.js`, `node -e ...`)" else "unavailable"}")
            appendLine("TOOLS: ${listOfNotNull(if (nativeBin("libjq.so") != null) "jq" else null, if (nativeBin("librg.so") != null) "rg (ripgrep)" else null).joinToString(", ").ifBlank { "standard" }}")
        }.trim()
    }
}
