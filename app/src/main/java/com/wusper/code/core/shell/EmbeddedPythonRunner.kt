package com.wusper.code.core.shell

import com.chaquo.python.Python
import java.io.File

object EmbeddedPythonRunner {

    fun isAvailable(): Boolean = runCatching { Python.isStarted() }.getOrDefault(false)

    /**
     * Runs a python3 invocation (e.g., "python3 script.py --foo" or "python3 -c 'print(1+1)'")
     * directly on Wusper Code's embedded native CPython 3.11 interpreter.
     */
    fun execute(command: String, workspaceDir: File, extraEnv: Map<String, String> = emptyMap()): ShellExecutionResult {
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
            val resultTuple = mod.callAttr("run_python_command", rawArgs, workspaceDir.absolutePath, extraEnv).asList()
            val exitCode = resultTuple[0].toInt()
            val output = resultTuple[1].toString()
            ShellExecutionResult(exitCode = exitCode, output = output)
        }.getOrElse { e ->
            ShellExecutionResult(exitCode = 1, output = "Embedded Python error: ${e.message}")
        }
    }
}
