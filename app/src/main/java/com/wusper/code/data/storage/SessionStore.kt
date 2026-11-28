package com.wusper.code.data.storage

import android.content.Context
import com.wusper.code.data.model.ChatSession
import com.wusper.code.data.model.SessionSummary
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class SessionStore(private val context: Context) {
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val sessionsDir: File
        get() = File(context.filesDir, "sessions").apply { if (!exists()) mkdirs() }

    private fun sessionFile(id: String): File = File(sessionsDir, "$id.json")

    fun listSummaries(): List<SessionSummary> {
        val files = sessionsDir.listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val s = json.decodeFromString<ChatSession>(file.readText())
                SessionSummary(
                    id = s.id,
                    title = s.title.ifBlank { "Untitled Session" },
                    updatedAtMs = s.updatedAtMs,
                    pinned = s.pinned,
                    messageCount = s.messages.size
                )
            }.getOrNull()
        }.sortedWith(compareByDescending<SessionSummary> { it.pinned }.thenByDescending { it.updatedAtMs })
    }

    fun loadSession(id: String): ChatSession? {
        val file = sessionFile(id)
        if (!file.exists()) return null
        return runCatching {
            json.decodeFromString<ChatSession>(file.readText())
        }.getOrNull()
    }

    fun saveSession(session: ChatSession) {
        runCatching {
            val target = sessionFile(session.id)
            val tmp = File(sessionsDir, "${session.id}.tmp")
            tmp.writeText(json.encodeToString(session))
            tmp.renameTo(target)
        }
    }

    fun deleteSession(id: String) {
        sessionFile(id).delete()
    }

    fun clearAll() {
        sessionsDir.listFiles()?.forEach { it.delete() }
    }

    fun totalStorageBytes(): Long {
        return sessionsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun exportAllAsJson(): String {
        val all = sessionsDir.listFiles { f -> f.name.endsWith(".json") }
            ?.mapNotNull { runCatching { json.decodeFromString<ChatSession>(it.readText()) }.getOrNull() }
            ?: emptyList()
        val pretty = Json { prettyPrint = true; encodeDefaults = true }
        return pretty.encodeToString(all)
    }
}
