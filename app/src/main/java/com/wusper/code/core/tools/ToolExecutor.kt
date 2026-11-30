package com.wusper.code.core.tools

import com.wusper.code.WusperApp
import com.wusper.code.core.auth.GoogleDriveOAuth
import com.wusper.code.data.model.AppSettings
import com.wusper.code.data.model.PermissionLevel
import com.wusper.code.data.model.ToolCategory
import com.wusper.code.data.model.ToolConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ToolExecResult(
    val ok: Boolean,
    val output: String
)

class ToolExecutor {

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private fun resolveWorkspaceFile(
        rawPath: String,
        workspaceDir: File,
        permissionLevel: PermissionLevel
    ): Result<File> = runCatching {
        val clean = rawPath.trim()
        require(clean.isNotEmpty()) { "Path cannot be empty" }
        val target = if (clean.startsWith("/")) File(clean) else File(workspaceDir, clean)
        val canonicalWs = workspaceDir.canonicalFile
        val canonicalTarget = target.canonicalFile
        if (permissionLevel != PermissionLevel.FULL_ACCESS) {
            val inside = canonicalTarget.path == canonicalWs.path ||
                canonicalTarget.path.startsWith(canonicalWs.path + File.separator)
            require(inside) {
                "Access denied: '$rawPath' escapes workspace (${canonicalWs.path})."
            }
        }
        canonicalTarget
    }

    suspend fun readFile(
        path: String,
        workspaceDir: File,
        settings: AppSettings
    ): ToolExecResult = withContext(Dispatchers.IO) {
        val resolved = resolveWorkspaceFile(path, workspaceDir, settings.permissionLevel)
        resolved.fold(
            onSuccess = { file ->
                if (!file.exists()) return@withContext ToolExecResult(false, "File not found: $path")
                if (file.isDirectory) {
                    val listing = file.listFiles()?.sortedBy { it.name }?.joinToString("\n") {
                        (if (it.isDirectory) "[DIR]  " else "[FILE] ") + it.name
                    }.orEmpty()
                    return@withContext ToolExecResult(true, listing.ifBlank { "(empty directory)" })
                }
                val text = runCatching { file.readText() }.getOrElse {
                    return@withContext ToolExecResult(false, "Read error: ${it.message}")
                }
                val limit = settings.maxCommandOutputChars.coerceIn(2000, 100_000)
                val finalOut = if (text.length > limit) {
                    text.substring(0, limit) + "\n...[truncated at $limit chars]"
                } else text
                ToolExecResult(true, finalOut)
            },
            onFailure = { ToolExecResult(false, it.message ?: "Invalid path") }
        )
    }

    suspend fun writeFile(
        path: String,
        content: String,
        workspaceDir: File,
        settings: AppSettings
    ): ToolExecResult = withContext(Dispatchers.IO) {
        val resolved = resolveWorkspaceFile(path, workspaceDir, settings.permissionLevel)
        resolved.fold(
            onSuccess = { file ->
                runCatching {
                    file.parentFile?.mkdirs()
                    file.writeText(content)
                    ToolExecResult(true, "Wrote ${content.length} chars to ${file.relativeToOrSelf(workspaceDir).path}")
                }.getOrElse {
                    ToolExecResult(false, "Write failed: ${it.message}")
                }
            },
            onFailure = { ToolExecResult(false, it.message ?: "Invalid path") }
        )
    }

    suspend fun editFile(
        path: String,
        body: String,
        workspaceDir: File,
        settings: AppSettings
    ): ToolExecResult = withContext(Dispatchers.IO) {
        val parts = body.split("<<<REPLACE>>>")
        if (parts.size != 2) {
            return@withContext ToolExecResult(
                false,
                "Invalid <edit> format. Use: old_snippet<<<REPLACE>>>new_snippet"
            )
        }
        val oldSnippet = parts[0].trim('\n', '\r')
        val newSnippet = parts[1].trim('\n', '\r')

        val resolved = resolveWorkspaceFile(path, workspaceDir, settings.permissionLevel)
        resolved.fold(
            onSuccess = { file ->
                if (!file.exists()) return@withContext ToolExecResult(false, "File not found: $path")
                val original = file.readText().replace("\r\n", "\n")
                val normOld = oldSnippet.replace("\r\n", "\n")
                val normNew = newSnippet.replace("\r\n", "\n")
                if (original.contains(normOld)) {
                    file.writeText(original.replaceFirst(normOld, normNew))
                    return@withContext ToolExecResult(true, "Successfully edited $path")
                }
                // Fallback: line-by-line trimmed-right whitespace match
                val origLines = original.lines()
                val oldLines = normOld.lines().map { it.trimEnd() }
                if (oldLines.isNotEmpty() && oldLines.size <= origLines.size) {
                    for (start in 0..(origLines.size - oldLines.size)) {
                        var allMatch = true
                        for (j in oldLines.indices) {
                            if (origLines[start + j].trimEnd() != oldLines[j]) {
                                allMatch = false
                                break
                            }
                        }
                        if (allMatch) {
                            val rebuilt = origLines.take(start) + normNew.lines() + origLines.drop(start + oldLines.size)
                            file.writeText(rebuilt.joinToString("\n"))
                            return@withContext ToolExecResult(true, "Successfully edited $path (normalized whitespace match at line ${start + 1})")
                        }
                    }
                }
                ToolExecResult(false, "Target snippet not found in $path (${origLines.size} lines). Read the file first or use <write> to overwrite cleanly.")
            },
            onFailure = { ToolExecResult(false, it.message ?: "Invalid path") }
        )
    }

    suspend fun fetchUrl(url: String, settings: AppSettings): ToolExecResult = withContext(Dispatchers.IO) {
        if (!settings.networkAccessEnabled) {
            return@withContext ToolExecResult(false, "Network access is disabled in Settings.")
        }
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext ToolExecResult(false, "Invalid URL: $cleanUrl")
        }
        runCatching {
            val req = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "WusperCode-Android/1.0")
                .get()
                .build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val cleaned = if (raw.contains("<html", ignoreCase = true)) {
                    raw.replace(Regex("(?s)<script.*?</script>"), " ")
                        .replace(Regex("(?s)<style.*?</style>"), " ")
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                } else {
                    raw
                }
                val limit = settings.maxCommandOutputChars.coerceIn(2000, 60_000)
                val out = if (cleaned.length > limit) cleaned.take(limit) + "\n...[truncated]" else cleaned
                ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$out")
            }
        }.getOrElse {
            ToolExecResult(false, "Fetch error: ${it.message}")
        }
    }

    suspend fun executeExternalTool(
        toolName: String,
        action: String,
        payload: String,
        settings: AppSettings
    ): ToolExecResult = withContext(Dispatchers.IO) {
        if (!settings.networkAccessEnabled) {
            return@withContext ToolExecResult(false, "Network access is disabled in Settings.")
        }
        val tool = settings.tools.firstOrNull {
            it.enabled && (it.id.equals(toolName, ignoreCase = true) || it.name.equals(toolName, ignoreCase = true))
        } ?: return@withContext ToolExecResult(false, "Tool '$toolName' is not enabled or not found in Tools Manager.")

        when (tool.category) {
            ToolCategory.GOOGLE_DRIVE -> runGoogleDrive(tool, action, payload)
            ToolCategory.GITHUB -> runGitHub(tool, action, payload)
            ToolCategory.WEB_SEARCH -> runWebSearch(tool, payload)
            ToolCategory.CUSTOM_HTTP -> runCustomHttp(tool, action, payload)
            ToolCategory.BUILTIN -> ToolExecResult(false, "Use native tags (<run>, <read>, <write>, <fetch>, <subagent>) for built-in tools.")
        }
    }

    private fun extractDriveSearchTerm(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        if (t.startsWith("{")) {
            val parsed = runCatching { Json.parseToJsonElement(t).jsonObject }.getOrNull()
            if (parsed != null) {
                return parsed["query"]?.jsonPrimitive?.contentOrNull
                    ?: parsed["q"]?.jsonPrimitive?.contentOrNull
                    ?: parsed["name"]?.jsonPrimitive?.contentOrNull
                    ?: parsed["keyword"]?.jsonPrimitive?.contentOrNull
                    ?: ""
            }
        }
        return t
    }

    private fun runGoogleDrive(tool: ToolConfig, action: String, payload: String): ToolExecResult {
        val first = runGoogleDriveWithToken(tool, action, payload, tool.apiKeyOrToken.trim())
        if (!first.ok && first.output.startsWith("HTTP 401")) {
            val fresh = runCatching {
                GoogleDriveOAuth.clearAndRefreshPlayServicesTokenBlocking(WusperApp.appContext, tool.apiKeyOrToken.trim())
            }.getOrNull()
            if (!fresh.isNullOrBlank() && fresh != tool.apiKeyOrToken.trim()) {
                return runGoogleDriveWithToken(tool, action, payload, fresh)
            }
        }
        return first
    }

    private fun runGoogleDriveWithToken(tool: ToolConfig, action: String, payload: String, overrideToken: String): ToolExecResult {
        val token = overrideToken
        if (token.isEmpty()) return ToolExecResult(false, "Google Drive token is not configured in Tools Manager.")
        val base = tool.endpointUrl.ifBlank { "https://www.googleapis.com/drive/v3" }.trimEnd('/')
        val commonParams = "pageSize=50&supportsAllDrives=true&includeItemsFromAllDrives=true&orderBy=modifiedTime%20desc&fields=files(id,name,mimeType,modifiedTime,size)"

        return runCatching {
            when (action.lowercase()) {
                "tokeninfo", "whoami", "status" -> {
                    val url = "https://www.googleapis.com/oauth2/v3/tokeninfo?access_token=${URLEncoder.encode(token, "UTF-8")}"
                    val req = Request.Builder().url(url).get().build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty().take(4000)
                        ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
                    }
                }
                "list" -> {
                    val q = if (tool.extraParam1.isNotBlank()) {
                        "'${tool.extraParam1.trim()}' in parents and trashed = false"
                    } else {
                        "trashed = false"
                    }
                    val url = "$base/files?$commonParams&q=${URLEncoder.encode(q, "UTF-8")}"
                    val req = Request.Builder().url(url).header("Authorization", "Bearer $token").get().build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty().take(16000)
                        ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
                    }
                }
                "search" -> {
                    val term = extractDriveSearchTerm(payload)
                    val q = when {
                        term.isBlank() -> "trashed = false"
                        term.contains(" contains ") || term.contains(" in parents") -> term
                        else -> {
                            val words = term.split(Regex("\\s+")).filter { it.isNotBlank() }
                            val clauses = words.joinToString(" and ") { w ->
                                val safe = w.replace("'", "\\'")
                                "(name contains '$safe' or fullText contains '$safe')"
                            }
                            "$clauses and trashed = false"
                        }
                    }
                    val url = "$base/files?$commonParams&q=${URLEncoder.encode(q, "UTF-8")}"
                    val req = Request.Builder().url(url).header("Authorization", "Bearer $token").get().build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty().take(16000)
                        ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
                    }
                }
                "read" -> {
                    val rawId = extractDriveSearchTerm(payload).ifBlank { payload.trim() }
                    val mediaUrl = "$base/files/$rawId?alt=media&supportsAllDrives=true"
                    val req = Request.Builder().url(mediaUrl).header("Authorization", "Bearer $token").get().build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty().take(16000)
                        if (resp.isSuccessful) {
                            ToolExecResult(true, "HTTP ${resp.code}\n$text")
                        } else if (resp.code == 403 && text.contains("fileNotDownloadable", ignoreCase = true)) {
                            // Native Google Docs / Sheets: export as plain text automatically
                            val exportUrl = "$base/files/$rawId/export?mimeType=text/plain"
                            val expReq = Request.Builder().url(exportUrl).header("Authorization", "Bearer $token").get().build()
                            http.newCall(expReq).execute().use { expResp ->
                                val expText = expResp.body?.string().orEmpty().take(16000)
                                ToolExecResult(expResp.isSuccessful, "HTTP ${expResp.code} (exported)\n$expText")
                            }
                        } else {
                            ToolExecResult(false, "HTTP ${resp.code}\n$text")
                        }
                    }
                }
                else -> ToolExecResult(false, "Unsupported Google Drive action '$action'. Supported: list, search, read, tokeninfo.")
            }
        }.getOrElse { ToolExecResult(false, "Google Drive error: ${it.message}") }
    }

    private fun runGitHub(tool: ToolConfig, action: String, payload: String): ToolExecResult {
        val token = tool.apiKeyOrToken.trim()
        if (token.isEmpty()) return ToolExecResult(false, "GitHub PAT is not configured in Tools Manager.")
        val base = tool.endpointUrl.ifBlank { "https://api.github.com" }.trimEnd('/')

        return runCatching {
            val req = when (action.lowercase()) {
                "list_repos" -> Request.Builder()
                    .url("$base/user/repos?sort=updated&per_page=20")
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .get().build()
                "search_code" -> Request.Builder()
                    .url("$base/search/code?q=${URLEncoder.encode(payload.trim(), "UTF-8")}&per_page=10")
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "application/vnd.github+json")
                    .get().build()
                "read_file" -> {
                    // payload: owner/repo/path/to/file
                    val parts = payload.trim().split("/", limit = 3)
                    if (parts.size < 3) return ToolExecResult(false, "Usage: owner/repo/path/to/file")
                    Request.Builder()
                        .url("$base/repos/${parts[0]}/${parts[1]}/contents/${parts[2]}")
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "application/vnd.github.raw+json")
                        .get().build()
                }
                else -> return ToolExecResult(false, "Unsupported GitHub action '$action'. Supported: list_repos, search_code, read_file.")
            }
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty().take(16000)
                ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
            }
        }.getOrElse { ToolExecResult(false, "GitHub error: ${it.message}") }
    }

    private fun runWebSearch(tool: ToolConfig, query: String): ToolExecResult {
        val key = tool.apiKeyOrToken.trim()
        if (key.isEmpty()) return ToolExecResult(false, "Web Search API key is not configured in Tools Manager.")
        val endpoint = tool.endpointUrl.ifBlank { "https://api.tavily.com/search" }
        return runCatching {
            val bodyJson = buildJsonObject {
                put("api_key", key)
                put("query", query.trim())
                put("max_results", 5)
            }.toString()
            val req = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            http.newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty().take(16000)
                ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
            }
        }.getOrElse { ToolExecResult(false, "Web Search error: ${it.message}") }
    }

    private fun runCustomHttp(tool: ToolConfig, action: String, payload: String): ToolExecResult {
        val url = tool.endpointUrl.trim()
        if (url.isEmpty()) return ToolExecResult(false, "Custom tool endpoint URL is empty.")
        val method = tool.extraParam2.ifBlank { "POST" }.uppercase()
        val authHeader = tool.extraParam1.ifBlank { "Authorization" }
        return runCatching {
            val builder = Request.Builder().url(url)
            if (tool.apiKeyOrToken.isNotBlank()) {
                val value = if (authHeader.equals("Authorization", ignoreCase = true) && !tool.apiKeyOrToken.startsWith("Bearer ")) {
                    "Bearer ${tool.apiKeyOrToken.trim()}"
                } else tool.apiKeyOrToken.trim()
                builder.header(authHeader, value)
            }
            if (method == "GET") {
                builder.get()
            } else {
                val body = buildJsonObject {
                    put("action", action)
                    put("payload", payload)
                }.toString()
                builder.method(method, body.toRequestBody("application/json; charset=utf-8".toMediaType()))
            }
            http.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty().take(16000)
                ToolExecResult(resp.isSuccessful, "HTTP ${resp.code}\n$text")
            }
        }.getOrElse { ToolExecResult(false, "Custom tool error: ${it.message}") }
    }
}
