package com.wusper.code.data.storage

import android.content.Context
import com.wusper.code.data.model.AppSettings
import com.wusper.code.data.model.DefaultTools
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class SettingsStore(private val context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val configDir: File
        get() = File(context.filesDir, "config").apply { if (!exists()) mkdirs() }

    private val settingsFile: File
        get() = File(configDir, "settings.json")

    fun load(): AppSettings {
        if (!settingsFile.exists()) return AppSettings()
        return runCatching {
            val loaded = json.decodeFromString<AppSettings>(settingsFile.readText())
            loaded.copy(
                tools = if (loaded.tools.isEmpty()) DefaultTools.create() else loaded.tools,
                maxAgentSteps = if (loaded.maxAgentSteps == 25) 120 else loaded.maxAgentSteps,
                commandTimeoutSeconds = if (loaded.commandTimeoutSeconds == 60) 300 else loaded.commandTimeoutSeconds,
                requestTimeoutSeconds = if (loaded.requestTimeoutSeconds == 180) 300 else loaded.requestTimeoutSeconds
            )
        }.getOrElse {
            AppSettings()
        }
    }

    fun save(settings: AppSettings) {
        runCatching {
            val tmp = File(configDir, "settings.json.tmp")
            tmp.writeText(json.encodeToString(settings))
            tmp.renameTo(settingsFile)
        }
    }

    fun getPrivateWorkspaceDir(): File {
        return File(context.filesDir, "workspace").apply {
            if (!exists()) mkdirs()
        }
    }

    fun getBackgroundsDir(): File {
        return File(context.filesDir, "backgrounds").apply {
            if (!exists()) mkdirs()
        }
    }

    fun exportConfigJson(settings: AppSettings, includeSecrets: Boolean): String {
        val sanitized = if (includeSecrets) {
            settings
        } else {
            settings.copy(
                apiKey = "",
                tools = settings.tools.map { it.copy(apiKeyOrToken = "") }
            )
        }
        return json.encodeToString(sanitized)
    }

    fun importConfigJson(raw: String): Result<AppSettings> = runCatching {
        json.decodeFromString<AppSettings>(raw)
    }
}
