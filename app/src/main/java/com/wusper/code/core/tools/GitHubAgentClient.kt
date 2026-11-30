package com.wusper.code.core.tools

import android.util.Base64
import com.wusper.code.data.model.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream

/**
 * Full native GitHub REST + Git Data API client for Wusper Code's <github> tag.
 * Works natively on Android without requiring an external git binary!
 *
 * Supported actions:
 *  - whoami
 *  - list_repos [limit]
 *  - create_repo <name> [private|public] [description]
 *  - repo_info <owner/repo>
 *  - clone <owner/repo> [branch] [target_dir]
 *  - push <owner/repo> <branch> <commit_message> [local_subdir]
 *  - branches <owner/repo>
 *  - create_branch <owner/repo> <new_branch> [from_branch]
 *  - commits <owner/repo> [branch] [limit]
 *  - read_file <owner/repo> <path> [ref]
 *  - write_file <owner/repo> <path> <branch> <commit_msg>\n<file_content>
 *  - issues <owner/repo> [open|closed]
 *  - create_issue <owner/repo> <title> | <body>
 *  - pulls <owner/repo> [open|closed]
 *  - create_pr <owner/repo> <head> <base> <title> | <body>
 *  - actions <owner/repo>
 *  - releases <owner/repo>
 *  - create_release <owner/repo> <tag> <name> | <body>
 *  - search_code <query>
 */
class GitHubAgentClient {

    private val json = Json { ignoreUnknownKeys = true }
    private val http = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private fun resolvePat(settings: AppSettings): String {
        if (settings.githubPat.isNotBlank()) return settings.githubPat.trim()
        return settings.tools.firstOrNull { it.id == "github" }?.apiKeyOrToken?.trim().orEmpty()
    }

    private fun apiReq(method: String, path: String, pat: String, body: JsonElement? = null): Pair<Int, String> {
        val url = if (path.startsWith("http")) path else "https://api.github.com$path"
        val rb = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "WusperCode-Android/1.0")
        when (method.uppercase()) {
            "GET" -> rb.get()
            "DELETE" -> rb.delete()
            else -> {
                val payload = (body?.toString() ?: "{}").toRequestBody("application/json; charset=utf-8".toMediaType())
                rb.method(method.uppercase(), payload)
            }
        }
        http.newCall(rb.build()).execute().use { resp ->
            return resp.code to resp.body?.string().orEmpty()
        }
    }

    fun isMutatingAction(action: String): Boolean = action.lowercase() in setOf(
        "push", "create_repo", "create_branch", "write_file", "create_issue", "create_pr", "create_release"
    )

    suspend fun testPat(pat: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(pat.isNotBlank()) { "PAT is empty" }
            val req = Request.Builder()
                .url("https://api.github.com/user")
                .header("Authorization", "Bearer ${pat.trim()}")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "WusperCode-Android/1.0")
                .get().build()
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}: ${raw.take(200)}")
                val obj = json.parseToJsonElement(raw).jsonObject
                val login = obj["login"]?.jsonPrimitive?.contentOrNull ?: "unknown"
                val scopes = resp.header("X-OAuth-Scopes") ?: "(fine-grained)"
                "$login · scopes: $scopes"
            }
        }
    }

    suspend fun execute(
        actionAttr: String,
        body: String,
        workspaceDir: File,
        settings: AppSettings
    ): ToolExecResult = withContext(Dispatchers.IO) {
        if (!settings.networkAccessEnabled) {
            return@withContext ToolExecResult(false, "Network access is disabled in Settings.")
        }
        val pat = resolvePat(settings)
        if (pat.isBlank()) {
            return@withContext ToolExecResult(false, "GitHub PAT is not configured. Add it in Settings → GitHub.")
        }

        val lines = body.trim().lines()
        val firstLine = lines.firstOrNull().orEmpty().trim()
        val (action, argsLine) = if (actionAttr.isNotBlank()) {
            actionAttr.trim().lowercase() to firstLine
        } else {
            val parts = firstLine.split(Regex("\\s+"), limit = 2)
            parts.getOrElse(0) { "" }.lowercase() to parts.getOrElse(1) { "" }.trim()
        }
        val restBody = if (lines.size > 1) lines.drop(1).joinToString("\n") else ""

        runCatching {
            when (action) {
                "whoami" -> {
                    val (code, raw) = apiReq("GET", "/user", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val obj = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(true, "User: ${obj["login"]?.jsonPrimitive?.contentOrNull}\nURL: ${obj["html_url"]?.jsonPrimitive?.contentOrNull}")
                }

                "list_repos" -> {
                    val limit = argsLine.toIntOrNull()?.coerceIn(1, 50) ?: 20
                    val (code, raw) = apiReq("GET", "/user/repos?sort=updated&per_page=$limit", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { el ->
                        val o = el.jsonObject
                        val name = o["full_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                        val priv = if (o["private"]?.jsonPrimitive?.booleanOrNull == true) "private" else "public"
                        val defBr = o["default_branch"]?.jsonPrimitive?.contentOrNull ?: "main"
                        "- $name ($priv, default=$defBr)"
                    }
                    ToolExecResult(true, out.ifBlank { "(no repositories)" })
                }

                "create_repo" -> {
                    val parts = argsLine.split(Regex("\\s+"), limit = 3)
                    val repoName = parts.getOrElse(0) { "" }
                    if (repoName.isBlank()) return@withContext ToolExecResult(false, "Usage: create_repo <name> [private|public] [description]")
                    val isPrivate = parts.getOrElse(1) { "public" }.equals("private", ignoreCase = true)
                    val desc = parts.getOrElse(2) { "" }
                    val payload = buildJsonObject {
                        put("name", repoName)
                        put("private", isPrivate)
                        if (desc.isNotBlank()) put("description", desc)
                        put("auto_init", true)
                    }
                    val (code, raw) = apiReq("POST", "/user/repos", pat, payload)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val obj = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(true, "Created repo: ${obj["full_name"]?.jsonPrimitive?.contentOrNull}\nURL: ${obj["html_url"]?.jsonPrimitive?.contentOrNull}")
                }

                "repo_info" -> {
                    val repo = resolveRepo(argsLine, settings)
                    val (code, raw) = apiReq("GET", "/repos/$repo", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val o = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(
                        true,
                        "Repo: ${o["full_name"]?.jsonPrimitive?.contentOrNull}\n" +
                            "Default Branch: ${o["default_branch"]?.jsonPrimitive?.contentOrNull}\n" +
                            "Private: ${o["private"]?.jsonPrimitive?.booleanOrNull}\n" +
                            "Description: ${o["description"]?.jsonPrimitive?.contentOrNull.orEmpty()}\n" +
                            "URL: ${o["html_url"]?.jsonPrimitive?.contentOrNull}"
                    )
                }

                "clone" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val branch = parts.getOrElse(1) { settings.githubDefaultBranch.ifBlank { "main" } }
                    val targetName = parts.getOrElse(2) { repo.substringAfterLast('/') }
                    val targetDir = File(workspaceDir, targetName).apply { mkdirs() }
                    cloneViaTarball(repo, branch, pat, targetDir)
                }

                "push" -> {
                    // push <owner/repo> <branch> <local_subdir_or_.> | <commit_message>
                    val splitMsg = argsLine.split("|", limit = 2)
                    val headParts = splitMsg[0].trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(headParts.getOrElse(0) { "" }, settings)
                    val branch = headParts.getOrElse(1) { settings.githubDefaultBranch.ifBlank { "main" } }
                    val subDir = headParts.getOrElse(2) { "." }
                    val commitMsg = splitMsg.getOrNull(1)?.trim()?.ifBlank { null }
                        ?: restBody.trim().ifBlank { "chore: push from Wusper Code" }
                    val sourceDir = if (subDir == "." || subDir.isBlank()) workspaceDir else File(workspaceDir, subDir)
                    if (!sourceDir.exists() || !sourceDir.isDirectory) {
                        return@withContext ToolExecResult(false, "Local directory not found: ${sourceDir.absolutePath}")
                    }
                    pushDirectoryAtomic(repo, branch, commitMsg, sourceDir, pat)
                }

                "branches" -> {
                    val repo = resolveRepo(argsLine, settings)
                    val (code, raw) = apiReq("GET", "/repos/$repo/branches?per_page=30", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { b ->
                        val o = b.jsonObject
                        "- ${o["name"]?.jsonPrimitive?.contentOrNull} (${o["commit"]?.jsonObject?.get("sha")?.jsonPrimitive?.contentOrNull?.take(8)})"
                    }
                    ToolExecResult(true, out.ifBlank { "(no branches)" })
                }

                "create_branch" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val newBranch = parts.getOrElse(1) { "" }
                    val fromBranch = parts.getOrElse(2) { settings.githubDefaultBranch.ifBlank { "main" } }
                    if (newBranch.isBlank()) return@withContext ToolExecResult(false, "Usage: create_branch <owner/repo> <new_branch> [from_branch]")
                    val (c1, r1) = apiReq("GET", "/repos/$repo/git/ref/heads/$fromBranch", pat)
                    if (c1 !in 200..299) return@withContext ToolExecResult(false, "Base branch '$fromBranch' not found (HTTP $c1)")
                    val baseSha = json.parseToJsonElement(r1).jsonObject["object"]?.jsonObject?.get("sha")?.jsonPrimitive?.contentOrNull.orEmpty()
                    val (c2, r2) = apiReq("POST", "/repos/$repo/git/refs", pat, buildJsonObject {
                        put("ref", "refs/heads/$newBranch")
                        put("sha", baseSha)
                    })
                    ToolExecResult(c2 in 200..299, if (c2 in 200..299) "Created branch '$newBranch' from '$fromBranch' ($baseSha)" else "HTTP $c2: ${r2.take(400)}")
                }

                "commits" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val branch = parts.getOrElse(1) { settings.githubDefaultBranch.ifBlank { "main" } }
                    val limit = parts.getOrElse(2) { "15" }.toIntOrNull()?.coerceIn(1, 30) ?: 15
                    val (code, raw) = apiReq("GET", "/repos/$repo/commits?sha=$branch&per_page=$limit", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { c ->
                        val o = c.jsonObject
                        val sha = o["sha"]?.jsonPrimitive?.contentOrNull?.take(8).orEmpty()
                        val msg = o["commit"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull?.lines()?.firstOrNull().orEmpty()
                        "- $sha $msg"
                    }
                    ToolExecResult(true, out.ifBlank { "(no commits)" })
                }

                "read_file" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val path = parts.getOrElse(1) { "" }.trimStart('/')
                    val ref = parts.getOrElse(2) { "" }
                    val qRef = if (ref.isNotBlank()) "?ref=${URLEncoder.encode(ref, "UTF-8")}" else ""
                    val req = Request.Builder()
                        .url("https://api.github.com/repos/$repo/contents/$path$qRef")
                        .header("Authorization", "Bearer $pat")
                        .header("Accept", "application/vnd.github.raw+json")
                        .header("User-Agent", "WusperCode-Android/1.0")
                        .get().build()
                    http.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty().take(24000)
                        ToolExecResult(resp.isSuccessful, if (resp.isSuccessful) text else "HTTP ${resp.code}: ${text.take(400)}")
                    }
                }

                "write_file" -> {
                    val parts = argsLine.split(Regex("\\s+"), limit = 4)
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val path = parts.getOrElse(1) { "" }.trimStart('/')
                    val branch = parts.getOrElse(2) { settings.githubDefaultBranch.ifBlank { "main" } }
                    val msg = parts.getOrElse(3) { "update $path" }
                    // Check existing SHA if updating
                    val (c0, r0) = apiReq("GET", "/repos/$repo/contents/$path?ref=$branch", pat)
                    val existingSha = if (c0 == 200) {
                        runCatching { json.parseToJsonElement(r0).jsonObject["sha"]?.jsonPrimitive?.contentOrNull }.getOrNull()
                    } else null
                    val b64 = Base64.encodeToString(restBody.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                    val payload = buildJsonObject {
                        put("message", msg)
                        put("content", b64)
                        put("branch", branch)
                        if (!existingSha.isNullOrBlank()) put("sha", existingSha)
                    }
                    val (c1, r1) = apiReq("PUT", "/repos/$repo/contents/$path", pat, payload)
                    ToolExecResult(c1 in 200..299, if (c1 in 200..299) "Committed $path to $repo@$branch" else "HTTP $c1: ${r1.take(400)}")
                }

                "issues" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val state = parts.getOrElse(1) { "open" }
                    val (code, raw) = apiReq("GET", "/repos/$repo/issues?state=$state&per_page=20", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { it.jsonObject.let { o -> "#${o["number"]} [${o["state"]?.jsonPrimitive?.contentOrNull}] ${o["title"]?.jsonPrimitive?.contentOrNull}" } }
                    ToolExecResult(true, out.ifBlank { "(no issues)" })
                }

                "create_issue" -> {
                    val split = argsLine.split("|", limit = 2)
                    val head = split[0].trim().split(Regex("\\s+"), limit = 2)
                    val repo = resolveRepo(head.getOrElse(0) { "" }, settings)
                    val title = head.getOrElse(1) { "" }
                    val issueBody = split.getOrNull(1)?.trim() ?: restBody
                    val (code, raw) = apiReq("POST", "/repos/$repo/issues", pat, buildJsonObject {
                        put("title", title)
                        put("body", issueBody)
                    })
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(400)}")
                    val o = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(true, "Created Issue #${o["number"]}: ${o["html_url"]?.jsonPrimitive?.contentOrNull}")
                }

                "pulls" -> {
                    val parts = argsLine.split(Regex("\\s+")).filter { it.isNotBlank() }
                    val repo = resolveRepo(parts.getOrElse(0) { "" }, settings)
                    val state = parts.getOrElse(1) { "open" }
                    val (code, raw) = apiReq("GET", "/repos/$repo/pulls?state=$state&per_page=20", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { it.jsonObject.let { o -> "PR #${o["number"]} [${o["state"]?.jsonPrimitive?.contentOrNull}] ${o["title"]?.jsonPrimitive?.contentOrNull}" } }
                    ToolExecResult(true, out.ifBlank { "(no pull requests)" })
                }

                "create_pr" -> {
                    val split = argsLine.split("|", limit = 2)
                    val headParts = split[0].trim().split(Regex("\\s+"), limit = 4)
                    val repo = resolveRepo(headParts.getOrElse(0) { "" }, settings)
                    val headBr = headParts.getOrElse(1) { "" }
                    val baseBr = headParts.getOrElse(2) { settings.githubDefaultBranch.ifBlank { "main" } }
                    val title = headParts.getOrElse(3) { "PR from $headBr" }
                    val prBody = split.getOrNull(1)?.trim() ?: restBody
                    val (code, raw) = apiReq("POST", "/repos/$repo/pulls", pat, buildJsonObject {
                        put("title", title)
                        put("head", headBr)
                        put("base", baseBr)
                        put("body", prBody)
                    })
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(400)}")
                    val o = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(true, "Created PR #${o["number"]}: ${o["html_url"]?.jsonPrimitive?.contentOrNull}")
                }

                "actions" -> {
                    val repo = resolveRepo(argsLine, settings)
                    val (code, raw) = apiReq("GET", "/repos/$repo/actions/runs?per_page=10", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonObject["workflow_runs"]?.jsonArray ?: JsonArray(emptyList())
                    val out = arr.joinToString("\n") { el ->
                        val o = el.jsonObject
                        "- #${o["run_number"]} ${o["name"]?.jsonPrimitive?.contentOrNull}: ${o["status"]?.jsonPrimitive?.contentOrNull} / ${o["conclusion"]?.jsonPrimitive?.contentOrNull}"
                    }
                    ToolExecResult(true, out.ifBlank { "(no workflow runs)" })
                }

                "releases" -> {
                    val repo = resolveRepo(argsLine, settings)
                    val (code, raw) = apiReq("GET", "/repos/$repo/releases?per_page=10", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val arr = json.parseToJsonElement(raw).jsonArray
                    val out = arr.joinToString("\n") { el ->
                        val o = el.jsonObject
                        "- ${o["tag_name"]?.jsonPrimitive?.contentOrNull}: ${o["name"]?.jsonPrimitive?.contentOrNull} (${o["html_url"]?.jsonPrimitive?.contentOrNull})"
                    }
                    ToolExecResult(true, out.ifBlank { "(no releases)" })
                }

                "create_release" -> {
                    val split = argsLine.split("|", limit = 2)
                    val head = split[0].trim().split(Regex("\\s+"), limit = 3)
                    val repo = resolveRepo(head.getOrElse(0) { "" }, settings)
                    val tag = head.getOrElse(1) { "" }
                    val name = head.getOrElse(2) { tag }
                    val relBody = split.getOrNull(1)?.trim() ?: restBody
                    val (code, raw) = apiReq("POST", "/repos/$repo/releases", pat, buildJsonObject {
                        put("tag_name", tag)
                        put("name", name)
                        put("body", relBody)
                        put("generate_release_notes", relBody.isBlank())
                    })
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(400)}")
                    val o = json.parseToJsonElement(raw).jsonObject
                    ToolExecResult(true, "Published Release ${o["tag_name"]?.jsonPrimitive?.contentOrNull}: ${o["html_url"]?.jsonPrimitive?.contentOrNull}")
                }

                "search_code" -> {
                    val q = URLEncoder.encode(argsLine, "UTF-8")
                    val (code, raw) = apiReq("GET", "/search/code?q=$q&per_page=15", pat)
                    if (code !in 200..299) return@withContext ToolExecResult(false, "HTTP $code: ${raw.take(500)}")
                    val items = json.parseToJsonElement(raw).jsonObject["items"]?.jsonArray ?: JsonArray(emptyList())
                    val out = items.joinToString("\n") { el ->
                        val o = el.jsonObject
                        val repoName = o["repository"]?.jsonObject?.get("full_name")?.jsonPrimitive?.contentOrNull.orEmpty()
                        "- $repoName : ${o["path"]?.jsonPrimitive?.contentOrNull}"
                    }
                    ToolExecResult(true, out.ifBlank { "(no matches)" })
                }

                else -> ToolExecResult(
                    false,
                    "Unknown <github> action '$action'. Supported: whoami, list_repos, create_repo, repo_info, clone, push, branches, create_branch, commits, read_file, write_file, issues, create_issue, pulls, create_pr, actions, releases, create_release, search_code."
                )
            }
        }.getOrElse {
            ToolExecResult(false, "GitHub error: ${it.message}")
        }
    }

    private fun resolveRepo(raw: String, settings: AppSettings): String {
        val clean = raw.trim().removePrefix("https://github.com/").removeSuffix(".git").trim('/')
        if (clean.contains("/")) return clean
        val owner = settings.githubDefaultOwner.trim()
        return if (owner.isNotBlank() && clean.isNotBlank()) "$owner/$clean" else clean
    }

    /**
     * Clones a GitHub repo (public or private) by downloading its tarball and extracting with pure Kotlin tar reader.
     */
    private fun cloneViaTarball(repo: String, branch: String, pat: String, targetDir: File): ToolExecResult {
        val req = Request.Builder()
            .url("https://api.github.com/repos/$repo/tarball/${URLEncoder.encode(branch, "UTF-8")}")
            .header("Authorization", "Bearer $pat")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "WusperCode-Android/1.0")
            .get().build()

        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                return ToolExecResult(false, "Clone failed (HTTP ${resp.code}): ${resp.body?.string().orEmpty().take(300)}")
            }
            val bodyStream = resp.body?.byteStream() ?: return ToolExecResult(false, "Empty tarball response")
            var extractedFiles = 0
            GZIPInputStream(BufferedInputStream(bodyStream)).use { gzis ->
                val header = ByteArray(512)
                while (true) {
                    val read = readFully(gzis, header)
                    if (read < 512 || header.all { it == 0.toByte() }) break
                    val rawName = String(header, 0, 100, Charsets.UTF_8).trimEnd('\u0000').trim()
                    val sizeStr = String(header, 124, 12, Charsets.UTF_8).trimEnd('\u0000', ' ').trim()
                    val fileSize = sizeStr.toLongOrNull(8) ?: 0L
                    val typeFlag = header[156].toInt().toChar()

                    val stripped = rawName.substringAfter('/', "")
                    if (stripped.isNotEmpty() && !stripped.contains("..")) {
                        val outFile = File(targetDir, stripped)
                        if (typeFlag == '5' || rawName.endsWith("/")) {
                            outFile.mkdirs()
                        } else if (typeFlag == '0' || typeFlag == '\u0000') {
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { fos ->
                                copyExact(gzis, fos, fileSize)
                            }
                            extractedFiles++
                        } else {
                            skipExact(gzis, fileSize)
                        }
                    } else {
                        skipExact(gzis, fileSize)
                    }

                    val pad = ((512 - (fileSize % 512)) % 512)
                    if (pad > 0) skipExact(gzis, pad)
                }
            }
            return ToolExecResult(true, "Cloned $repo@$branch into ${targetDir.absolutePath} ($extractedFiles files extracted).")
        }
    }

    /**
     * Atomically pushes all files in sourceDir to GitHub using the Git Data API (blobs -> tree -> commit -> ref).
     */
    private fun pushDirectoryAtomic(
        repo: String,
        branch: String,
        commitMsg: String,
        sourceDir: File,
        pat: String
    ): ToolExecResult {
        val files = sourceDir.walkTopDown()
            .filter { it.isFile }
            .filter { f ->
                val rel = f.relativeTo(sourceDir).path
                !rel.startsWith(".git/") && !rel.startsWith(".tmp/") && !rel.startsWith(".attachments/") && f.length() <= 10 * 1024 * 1024
            }
            .toList()
        if (files.isEmpty()) return ToolExecResult(false, "No pushable files found in ${sourceDir.absolutePath}")
        if (files.size > 150) return ToolExecResult(false, "Too many files (${files.size} > 150 limit). Specify a subdirectory or use write_file.")

        val (cRef, rRef) = apiReq("GET", "/repos/$repo/git/ref/heads/$branch", pat)
        if (cRef !in 200..299) {
            return ToolExecResult(false, "Branch '$branch' not found on $repo (HTTP $cRef): ${rRef.take(300)}")
        }
        val parentSha = json.parseToJsonElement(rRef).jsonObject["object"]?.jsonObject?.get("sha")?.jsonPrimitive?.contentOrNull.orEmpty()

        val treeEntries = mutableListOf<JsonObject>()
        for (f in files) {
            val relPath = f.relativeTo(sourceDir).invariantSeparatorsPath
            val b64 = Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
            val (cb, rb) = apiReq("POST", "/repos/$repo/git/blobs", pat, buildJsonObject {
                put("content", b64)
                put("encoding", "base64")
            })
            if (cb !in 200..299) return ToolExecResult(false, "Blob upload failed for $relPath (HTTP $cb)")
            val blobSha = json.parseToJsonElement(rb).jsonObject["sha"]?.jsonPrimitive?.contentOrNull.orEmpty()
            treeEntries.add(buildJsonObject {
                put("path", relPath)
                put("mode", "100644")
                put("type", "blob")
                put("sha", blobSha)
            })
        }

        val (ct, rt) = apiReq("POST", "/repos/$repo/git/trees", pat, buildJsonObject {
            put("tree", JsonArray(treeEntries))
        })
        if (ct !in 200..299) return ToolExecResult(false, "Tree creation failed (HTTP $ct): ${rt.take(300)}")
        val treeSha = json.parseToJsonElement(rt).jsonObject["sha"]?.jsonPrimitive?.contentOrNull.orEmpty()

        val (cc, rc) = apiReq("POST", "/repos/$repo/git/commits", pat, buildJsonObject {
            put("message", commitMsg)
            put("tree", treeSha)
            put("parents", buildJsonArray { add(parentSha) })
        })
        if (cc !in 200..299) return ToolExecResult(false, "Commit creation failed (HTTP $cc): ${rc.take(300)}")
        val newCommitSha = json.parseToJsonElement(rc).jsonObject["sha"]?.jsonPrimitive?.contentOrNull.orEmpty()

        val (cu, ru) = apiReq("PATCH", "/repos/$repo/git/refs/heads/$branch", pat, buildJsonObject {
            put("sha", newCommitSha)
            put("force", false)
        })
        if (cu !in 200..299) return ToolExecResult(false, "Ref update failed (HTTP $cu): ${ru.take(300)}")
        return ToolExecResult(true, "Pushed ${files.size} files to $repo@$branch (commit ${newCommitSha.take(8)}): $commitMsg")
    }

    private fun readFully(input: java.io.InputStream, buf: ByteArray): Int {
        var total = 0
        while (total < buf.size) {
            val r = input.read(buf, total, buf.size - total)
            if (r <= 0) break
            total += r
        }
        return total
    }

    private fun copyExact(input: java.io.InputStream, out: java.io.OutputStream, count: Long) {
        var remaining = count
        val buf = ByteArray(8192)
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val r = input.read(buf, 0, toRead)
            if (r <= 0) break
            out.write(buf, 0, r)
            remaining -= r
        }
    }

    private fun skipExact(input: java.io.InputStream, count: Long) {
        var remaining = count
        val buf = ByteArray(4096)
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val r = input.read(buf, 0, toRead)
            if (r <= 0) break
            remaining -= r
        }
    }
}
