package com.wusper.code.core.shell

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
        Regex("""/sdcard(/|\s|$)"""),
        Regex("""/storage(/|\s|$)"""),
        Regex("""/data/data(/|\s|$)"""),
        Regex("""/etc(/|\s|$)"""),
        Regex("""/proc(/|\s|$)"""),
        Regex("""/sys(/|\s|$)"""),
        Regex("""~/""")
    )

    /**
     * Checks whether a command attempts to reference paths outside the workspace directory.
     */
    fun attemptsWorkspaceEscape(command: String, workspaceDirPath: String): Boolean {
        val trimmed = command.trim()
        if (escapePatterns.any { it.containsMatchIn(trimmed) }) {
            return true
        }
        // Check absolute paths that are neither inside workspace nor standard system binaries (/system/bin, /bin, /usr/bin, /dev/null)
        val absPathRegex = Regex("""(?<=^|\s|["'=])(/[a-zA-Z0-9._/\-]+)""")
        val allowedSystemPrefixes = listOf(
            workspaceDirPath.trimEnd('/'),
            "/system/bin",
            "/system/xbin",
            "/bin/",
            "/usr/bin/",
            "/dev/null"
        )
        for (match in absPathRegex.findAll(trimmed)) {
            val path = match.groupValues[1]
            val allowed = allowedSystemPrefixes.any { prefix ->
                path == prefix || path.startsWith("$prefix/")
            }
            if (!allowed) return true
        }
        return false
    }

    /**
     * Returns true if the command is considered safe & read-only for AUTO_REVIEW mode.
     */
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

    /**
     * Determines whether execution requires explicit user approval under the current PermissionLevel.
     */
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

    suspend fun execute(
        command: String,
        workspaceDir: File,
        settings: AppSettings,
        onOutputChunk: (String) -> Unit = {}
    ): ShellExecutionResult = withContext(Dispatchers.IO) {
        if (!workspaceDir.exists()) workspaceDir.mkdirs()

        // Enforce workspace jail if not FULL_ACCESS
        if (settings.permissionLevel != PermissionLevel.FULL_ACCESS &&
            ShellSafetyClassifier.attemptsWorkspaceEscape(command, workspaceDir.absolutePath)
        ) {
            return@withContext ShellExecutionResult(
                exitCode = 126,
                output = "Blocked: Command references a path outside the active workspace (${workspaceDir.absolutePath}). Switch to Full Access permission if intended.",
                blockedReason = "workspace_jail"
            )
        }

        // Enforce network restriction if disabled in settings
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

        val shellBin = settings.shellBinaryPath.ifBlank { "/system/bin/sh" }
        val actualShell = if (File(shellBin).exists()) shellBin else "/system/bin/sh"

        val wrappedCommand = if (settings.permissionLevel != PermissionLevel.FULL_ACCESS) {
            "cd \"${workspaceDir.absolutePath}\" && $command"
        } else {
            "cd \"${workspaceDir.absolutePath}\"; $command"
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
            settings.customEnvVarsRaw.lines().forEach { line ->
                val idx = line.indexOf('=')
                if (idx > 0) {
                    val k = line.substring(0, idx).trim()
                    val v = line.substring(idx + 1).trim()
                    if (k.isNotEmpty()) env[k] = v
                }
            }

            val process = pb.start()
            val outputBuilder = StringBuilder()
            val maxChars = settings.maxCommandOutputChars.coerceIn(1000, 100_000)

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

            val timeoutSec = settings.commandTimeoutSeconds.coerceIn(5, 600).toLong()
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

    /**
     * Probes local Linux shell capabilities for system context injection.
     */
    suspend fun inspectEnvironment(workspaceDir: File, settings: AppSettings): String = withContext(Dispatchers.IO) {
        val probe = """
            echo "OS: $(uname -srm 2>/dev/null || echo Android-Linux)"
            echo "SHELL: ${settings.shellBinaryPath}"
            echo "WORKSPACE: ${workspaceDir.absolutePath}"
            TOOLS=""
            for bin in sh toybox busybox ls cat grep sed awk find tar gzip unzip curl python3 git sqlite3; do
                if command -v ${'$'}bin >/dev/null 2>&1; then TOOLS="${'$'}TOOLS ${'$'}bin"; fi
            done
            echo "AVAILABLE_BINARIES:${'$'}TOOLS"
        """.trimIndent()
        val res = execute(
            command = probe,
            workspaceDir = workspaceDir,
            settings = settings.copy(permissionLevel = PermissionLevel.WORKSPACE_FULL, commandTimeoutSeconds = 10)
        )
        res.output.trim()
    }
}
