package com.wusper.code.core.shell

import com.chaquo.python.Python
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

object EmbeddedPythonRunner {

    fun isAvailable(): Boolean = runCatching { Python.isStarted() }.getOrDefault(false)

    private fun encodeEnv(extraEnv: Map<String, String>): String {
        if (extraEnv.isEmpty()) return ""
        return runCatching { Json.encodeToString(extraEnv) }.getOrDefault("")
    }

    fun execute(
        command: String,
        workspaceDir: File,
        extraEnv: Map<String, String> = emptyMap()
    ): ShellExecutionResult {
        if (!isAvailable()) {
            return ShellExecutionResult(
                exitCode = 127,
                output = "Embedded Python runtime is not started."
            )
        }
        val trimmed = command.trim()
        val rawArgs = when {
            trimmed.startsWith("python3 ") -> trimmed.removePrefix("python3 ").trim()
            trimmed == "python3" -> "--version"
            trimmed.startsWith("python ") -> trimmed.removePrefix("python ").trim()
            trimmed == "python" -> "--version"
            else -> trimmed
        }
        return runCatching {
            val py = Python.getInstance()
            val mod = py.getModule("wusper_runner")
            val resultTuple = mod.callAttr("run_python_command", rawArgs, workspaceDir.absolutePath, encodeEnv(extraEnv)).asList()
            val exitCode = resultTuple[0].toInt()
            val output = resultTuple[1].toString()
            ShellExecutionResult(exitCode = exitCode, output = output)
        }.getOrElse { e ->
            ShellExecutionResult(exitCode = 1, output = "Embedded Python error: ${e.message}")
        }
    }

    fun executeCode(
        code: String,
        workspaceDir: File,
        extraEnv: Map<String, String> = emptyMap()
    ): ShellExecutionResult {
        if (!isAvailable()) {
            return ShellExecutionResult(
                exitCode = 127,
                output = "Embedded Python runtime is not started."
            )
        }
        return runCatching {
            val py = Python.getInstance()
            val mod = py.getModule("wusper_runner")
            val resultTuple = mod.callAttr("run_python_code", code, workspaceDir.absolutePath, encodeEnv(extraEnv)).asList()
            val exitCode = resultTuple[0].toInt()
            val output = resultTuple[1].toString()
            ShellExecutionResult(exitCode = exitCode, output = output)
        }.getOrElse { e ->
            ShellExecutionResult(exitCode = 1, output = "Embedded Python error: ${e.message}")
        }
    }
}
