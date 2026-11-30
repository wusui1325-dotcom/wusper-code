package com.wusper.code.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wusper.code.core.agent.AgentEngine
import com.wusper.code.core.agent.ContextBuilder
import com.wusper.code.core.auth.GoogleDriveOAuth
import com.wusper.code.core.llm.LlmClient
import com.wusper.code.core.shell.LinuxShellExecutor
import com.wusper.code.core.tools.GitHubAgentClient
import com.wusper.code.data.model.*
import com.wusper.code.data.storage.SessionStore
import com.wusper.code.data.storage.SettingsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class AppScreen {
    ONBOARDING,
    WORKSPACE,
    TOOLS,
    SETTINGS
}

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val screen: AppScreen = AppScreen.WORKSPACE,
    val sidebarOpen: Boolean = false,
    val sessionSummaries: List<SessionSummary> = emptyList(),
    val activeSession: ChatSession = ChatSession(),
    val inputText: String = "",
    val pendingAttachments: List<AttachmentItem> = emptyList(),
    val isAgentRunning: Boolean = false,
    val isFetchingModels: Boolean = false,
    val modelsError: String? = null,
    val envDiagnostics: String = "",
    val statusBanner: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = SettingsStore(application)
    private val sessionStore = SessionStore(application)
    private val llmClient = LlmClient()
    private val shellExecutor = LinuxShellExecutor()
    private val githubClient = GitHubAgentClient()
    private val contextBuilder = ContextBuilder()
    private val agentEngine = AgentEngine(
        llmClient = llmClient,
        shellExecutor = shellExecutor,
        contextBuilder = contextBuilder
    )

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var activeAgentJob: Job? = null

    init {
        val loadedSettings = settingsStore.load()
        val summaries = sessionStore.listSummaries()
        val initialSession = summaries.firstOrNull()?.let { sessionStore.loadSession(it.id) }
            ?: ChatSession(workspacePathSnapshot = resolveWorkspaceDir(loadedSettings).absolutePath)

        _uiState.value = MainUiState(
            settings = loadedSettings,
            screen = if (loadedSettings.onboardingCompleted) AppScreen.WORKSPACE else AppScreen.ONBOARDING,
            sessionSummaries = summaries,
            activeSession = initialSession
        )

        refreshEnvDiagnostics()
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            settingsStore.save(updated)
            state.copy(settings = updated)
        }
    }

    fun completeOnboarding() {
        updateSettings { it.copy(onboardingCompleted = true) }
        _uiState.update { it.copy(screen = AppScreen.WORKSPACE) }
        refreshEnvDiagnostics()
    }

    fun reopenOnboarding() {
        _uiState.update { it.copy(screen = AppScreen.ONBOARDING, sidebarOpen = false) }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(screen = screen, sidebarOpen = false) }
    }

    fun toggleSidebar(open: Boolean? = null) {
        _uiState.update { it.copy(sidebarOpen = open ?: !it.sidebarOpen) }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    /**
     * Persists the currently active session to disk if it has messages and ephemeral mode is off.
     */
    private fun persistActiveSessionNow() {
        val state = _uiState.value
        if (state.settings.ephemeralSessionsByDefault) return
        val session = state.activeSession
        if (session.messages.isNotEmpty()) {
            val saved = session.copy(updatedAtMs = System.currentTimeMillis())
            sessionStore.saveSession(saved)
            _uiState.update { it.copy(sessionSummaries = sessionStore.listSummaries()) }
        }
    }

    fun createNewSession() {
        // Save current session BEFORE stopping and switching so in-progress history is never lost!
        persistActiveSessionNow()
        stopAgent()
        val ws = resolveWorkspaceDir(_uiState.value.settings).absolutePath
        val fresh = ChatSession(workspacePathSnapshot = ws)
        _uiState.update {
            it.copy(
                activeSession = fresh,
                sessionSummaries = sessionStore.listSummaries(),
                pendingAttachments = emptyList(),
                inputText = "",
                screen = AppScreen.WORKSPACE,
                sidebarOpen = false
            )
        }
    }

    fun openSession(id: String) {
        if (id == _uiState.value.activeSession.id) {
            _uiState.update { it.copy(sidebarOpen = false, screen = AppScreen.WORKSPACE) }
            return
        }
        persistActiveSessionNow()
        stopAgent()
        val loaded = sessionStore.loadSession(id) ?: return
        _uiState.update {
            it.copy(
                activeSession = loaded,
                sessionSummaries = sessionStore.listSummaries(),
                screen = AppScreen.WORKSPACE,
                sidebarOpen = false
            )
        }
    }

    fun togglePinSession(id: String) {
        val loaded = sessionStore.loadSession(id) ?: return
        sessionStore.saveSession(loaded.copy(pinned = !loaded.pinned))
        refreshSummaries()
    }

    fun deleteSession(id: String) {
        sessionStore.deleteSession(id)
        val summaries = sessionStore.listSummaries()
        val cur = _uiState.value.activeSession
        if (cur.id == id) {
            val next = summaries.firstOrNull()?.let { sessionStore.loadSession(it.id) } ?: ChatSession()
            _uiState.update { it.copy(activeSession = next, sessionSummaries = summaries) }
        } else {
            _uiState.update { it.copy(sessionSummaries = summaries) }
        }
    }

    fun clearAllSessions() {
        stopAgent()
        sessionStore.clearAll()
        _uiState.update {
            it.copy(
                sessionSummaries = emptyList(),
                activeSession = ChatSession(workspacePathSnapshot = resolveWorkspaceDir(it.settings).absolutePath),
                statusBanner = "History cleared"
            )
        }
    }

    fun exportAllSessionsJson(): String = sessionStore.exportAllAsJson()

    fun exportConfigJson(includeSecrets: Boolean): String =
        settingsStore.exportConfigJson(_uiState.value.settings, includeSecrets)

    fun importConfigJson(raw: String): Boolean {
        val res = settingsStore.importConfigJson(raw)
        return res.fold(
            onSuccess = { loaded ->
                val merged = loaded.copy(onboardingCompleted = true)
                settingsStore.save(merged)
                _uiState.update { it.copy(settings = merged, statusBanner = "Configuration imported") }
                true
            },
            onFailure = {
                _uiState.update { s -> s.copy(statusBanner = "Import failed: ${it.message}") }
                false
            }
        )
    }

    fun clearWorkspaceTempFiles(): Int {
        val ws = resolveWorkspaceDir()
        var deleted = 0
        listOf(".tmp", ".attachments").forEach { sub ->
            val dir = File(ws, sub)
            if (dir.exists() && dir.isDirectory) {
                dir.listFiles()?.forEach {
                    if (it.deleteRecursively()) deleted++
                }
            }
        }
        return deleted
    }

    fun previewCurrentSystemPrompt(): String {
        val s = _uiState.value.settings
        return contextBuilder.buildSystemPrompt(
            settings = s,
            workspaceDir = resolveWorkspaceDir(s),
            envDiagnostics = _uiState.value.envDiagnostics
        )
    }

    fun totalSessionsStorageBytes(): Long = sessionStore.totalStorageBytes()

    private fun refreshSummaries() {
        _uiState.update { it.copy(sessionSummaries = sessionStore.listSummaries()) }
    }

    fun resolveWorkspaceDir(settings: AppSettings = _uiState.value.settings): File {
        if (settings.workspaceMode == WorkspaceMode.DEVICE_STORAGE && settings.customWorkspaceDisplayPath.isNotBlank()) {
            val candidate = File(settings.customWorkspaceDisplayPath)
            // Verify both read AND write access so Linux shell doesn't hit Android 11+ media_rw 2770 permission denied
            if (candidate.exists() && candidate.isDirectory && candidate.canRead() && candidate.canWrite()) {
                return candidate
            }
        }
        return settingsStore.getPrivateWorkspaceDir()
    }

    fun onWorkspaceFolderPicked(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        val resolvedPath = resolveTreeUriToFilePath(uri)
        updateSettings {
            it.copy(
                workspaceMode = WorkspaceMode.DEVICE_STORAGE,
                customWorkspaceUri = uri.toString(),
                customWorkspaceDisplayPath = resolvedPath
            )
        }
        refreshEnvDiagnostics()
    }

    private fun resolveTreeUriToFilePath(uri: Uri): String {
        val docId = uri.lastPathSegment.orEmpty()
        if (docId.startsWith("primary:")) {
            val rel = docId.removePrefix("primary:")
            return File(Environment.getExternalStorageDirectory(), rel).absolutePath
        }
        return uri.path ?: settingsStore.getPrivateWorkspaceDir().absolutePath
    }

    fun onBackgroundImagePicked(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            runCatching {
                val bgFile = File(settingsStore.getBackgroundsDir(), "custom_bg_${System.currentTimeMillis()}.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    bgFile.outputStream().use { out -> input.copyTo(out) }
                }
                updateSettings { it.copy(customBackgroundPath = bgFile.absolutePath) }
            }
        }
    }

    fun clearCustomBackground() {
        val old = _uiState.value.settings.customBackgroundPath
        if (old.isNotBlank()) runCatching { File(old).delete() }
        updateSettings { it.copy(customBackgroundPath = "") }
    }

    fun addAttachmentFromUri(uri: Uri, type: AttachmentType) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            var displayName = "attachment"
            var sizeBytes = 0L
            app.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mime = app.contentResolver.getType(uri) ?: "application/octet-stream"
            val wsDir = resolveWorkspaceDir()
            val attachDir = File(wsDir, ".attachments").apply { if (!exists()) mkdirs() }
            val destFile = File(attachDir, displayName)
            var preview = ""
            runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { out -> input.copyTo(out) }
                }
                if (mime.startsWith("text/") || displayName.endsWith(".md") || displayName.endsWith(".json") ||
                    displayName.endsWith(".kt") || displayName.endsWith(".py") || displayName.endsWith(".txt")
                ) {
                    preview = destFile.readText().take(3000)
                }
            }

            val item = AttachmentItem(
                name = displayName,
                type = type,
                uriOrPath = destFile.absolutePath,
                mimeType = mime,
                previewText = preview,
                sizeBytes = sizeBytes
            )
            _uiState.update { it.copy(pendingAttachments = it.pendingAttachments + item) }
        }
    }

    fun addSourceItem(name: String, type: AttachmentType, uriOrPath: String, previewText: String = "") {
        val item = AttachmentItem(
            name = name,
            type = type,
            uriOrPath = uriOrPath,
            previewText = previewText
        )
        _uiState.update { it.copy(pendingAttachments = it.pendingAttachments + item) }
    }

    fun removeAttachment(id: String) {
        _uiState.update { it.copy(pendingAttachments = it.pendingAttachments.filterNot { a -> a.id == id }) }
    }

    fun fetchModelsFromProvider() {
        val settings = _uiState.value.settings
        if (settings.apiBaseUrl.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingModels = true, modelsError = null) }
            val res = llmClient.fetchModels(settings)
            res.fold(
                onSuccess = { models ->
                    val merged = if (models.isNotEmpty()) models else settings.cachedModels
                    val nextSelected = if (settings.selectedModel.isBlank() || (models.isNotEmpty() && settings.selectedModel !in models && settings.providerId == "custom")) {
                        merged.firstOrNull().orEmpty()
                    } else settings.selectedModel
                    updateSettings {
                        it.copy(
                            cachedModels = merged,
                            selectedModel = nextSelected.ifBlank { it.selectedModel }
                        )
                    }
                    _uiState.update { it.copy(isFetchingModels = false, modelsError = null) }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isFetchingModels = false,
                            modelsError = e.message ?: "Failed to fetch models"
                        )
                    }
                }
            )
        }
    }

    fun refreshEnvDiagnostics() {
        viewModelScope.launch {
            val settings = _uiState.value.settings
            val diag = shellExecutor.inspectEnvironment(resolveWorkspaceDir(settings), settings)
            _uiState.update { it.copy(envDiagnostics = diag) }
        }
    }

    fun sendOrInjectMessage(overrideText: String? = null) {
        val state = _uiState.value
        val text = (overrideText ?: state.inputText).trim()
        val attachments = state.pendingAttachments
        if (text.isEmpty() && attachments.isEmpty()) return

        // Mid-run injection: immediately render the injected bubble in UI, persist it, AND queue it for the active agent loop!
        if (state.isAgentRunning && state.settings.enableMidRunInjection) {
            val injectedMsg = ChatMessage(
                role = MessageRole.USER,
                text = text,
                attachments = attachments,
                isInjected = true
            )
            agentEngine.enqueueUserInjection(injectedMsg)
            val updatedSession = state.activeSession.copy(
                messages = state.activeSession.messages + injectedMsg,
                updatedAtMs = System.currentTimeMillis()
            )
            if (!state.settings.ephemeralSessionsByDefault) {
                sessionStore.saveSession(updatedSession)
            }
            _uiState.update {
                it.copy(
                    activeSession = updatedSession,
                    inputText = "",
                    pendingAttachments = emptyList()
                )
            }
            return
        }

        val userMsg = ChatMessage(
            role = MessageRole.USER,
            text = text,
            attachments = attachments
        )
        val curSession = state.activeSession
        val autoTitle = if (curSession.title.isBlank()) {
            text.replace('\n', ' ').take(42).ifBlank { "New Session" }
        } else curSession.title

        val updatedSession = curSession.copy(
            title = autoTitle,
            updatedAtMs = System.currentTimeMillis(),
            workspacePathSnapshot = resolveWorkspaceDir(state.settings).absolutePath,
            messages = curSession.messages + userMsg
        )
        if (!state.settings.ephemeralSessionsByDefault) {
            sessionStore.saveSession(updatedSession)
        }

        val runSessionId = updatedSession.id

        _uiState.update {
            it.copy(
                activeSession = updatedSession,
                sessionSummaries = sessionStore.listSummaries(),
                inputText = "",
                pendingAttachments = emptyList(),
                isAgentRunning = true
            )
        }

        activeAgentJob = viewModelScope.launch {
            try {
                val wsDir = resolveWorkspaceDir(_uiState.value.settings)
                val finalHistory = agentEngine.runAgentLoop(
                    initialHistory = updatedSession.messages,
                    settingsProvider = { _uiState.value.settings },
                    workspaceDir = wsDir,
                    onHistoryUpdated = { newHistory ->
                        if (_uiState.value.activeSession.id == runSessionId) {
                            val latestSession = _uiState.value.activeSession.copy(
                                messages = newHistory,
                                updatedAtMs = System.currentTimeMillis()
                            )
                            _uiState.update { it.copy(activeSession = latestSession) }
                        }
                    },
                    onPersistCheckpoint = { checkpointHistory ->
                        if (!_uiState.value.settings.ephemeralSessionsByDefault) {
                            val toSave = updatedSession.copy(
                                messages = checkpointHistory,
                                updatedAtMs = System.currentTimeMillis()
                            )
                            sessionStore.saveSession(toSave)
                            _uiState.update { it.copy(sessionSummaries = sessionStore.listSummaries()) }
                        }
                    }
                )
                val saved = updatedSession.copy(
                    messages = finalHistory,
                    updatedAtMs = System.currentTimeMillis()
                )
                if (!_uiState.value.settings.ephemeralSessionsByDefault) {
                    withContext(Dispatchers.IO) { sessionStore.saveSession(saved) }
                }
                _uiState.update {
                    it.copy(
                        activeSession = if (it.activeSession.id == runSessionId) saved else it.activeSession,
                        sessionSummaries = sessionStore.listSummaries(),
                        isAgentRunning = false
                    )
                }
            } catch (_: CancellationException) {
                persistActiveSessionNow()
                _uiState.update {
                    it.copy(
                        isAgentRunning = false,
                        sessionSummaries = sessionStore.listSummaries()
                    )
                }
            } catch (e: Exception) {
                persistActiveSessionNow()
                _uiState.update {
                    it.copy(
                        isAgentRunning = false,
                        statusBanner = e.message ?: "Agent error"
                    )
                }
            }
        }
    }

    fun stopAgent() {
        persistActiveSessionNow()
        agentEngine.cancelAllPending()
        activeAgentJob?.cancel()
        activeAgentJob = null
        _uiState.update { it.copy(isAgentRunning = false) }
    }

    fun approveBlock(blockId: String, approved: Boolean) {
        agentEngine.submitApproval(blockId, approved)
    }

    fun submitAskResponse(blockId: String, payload: String) {
        agentEngine.submitAskResponse(blockId, payload)
    }


    fun handleGoogleDriveOAuthRedirect(redirectUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(statusBanner = "Connecting Google Drive...") }
            val res = GoogleDriveOAuth.exchangeCodeForTokens(redirectUri)
            res.fold(
                onSuccess = { tokens ->
                    updateSettings { s ->
                        val updatedTools = s.tools.map { t ->
                            if (t.category == ToolCategory.GOOGLE_DRIVE) {
                                t.copy(
                                    enabled = true,
                                    apiKeyOrToken = tokens.accessToken,
                                    extraParam2 = tokens.refreshToken.ifBlank { t.extraParam2 }
                                )
                            } else t
                        }
                        s.copy(tools = updatedTools)
                    }
                    _uiState.update { it.copy(statusBanner = "Google Drive connected") }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(statusBanner = "Google Drive OAuth failed: ${e.message}") }
                }
            )
        }
    }


    fun onGoogleDriveAccessTokenReceived(accessToken: String, grantedScopes: String = "") {
        updateSettings { s ->
            val updatedTools = s.tools.map { t ->
                if (t.category == ToolCategory.GOOGLE_DRIVE) {
                    t.copy(enabled = true, apiKeyOrToken = accessToken)
                } else t
            }
            s.copy(tools = updatedTools)
        }
        val scopeInfo = if (grantedScopes.isNotBlank()) " ($grantedScopes)" else ""
        _uiState.update { it.copy(statusBanner = "Google Drive OK$scopeInfo") }
    }

    fun onGoogleDriveAuthError(error: String) {
        _uiState.update { it.copy(statusBanner = "Google Drive auth error: $error") }
    }


    fun upsertEnvCard(card: EnvProfileCard) {
        updateSettings { s ->
            val exists = s.envCards.any { it.id == card.id }
            val next = if (exists) s.envCards.map { if (it.id == card.id) card else it } else s.envCards + card
            s.copy(envCards = next)
        }
    }

    fun deleteEnvCard(id: String) {
        updateSettings { s -> s.copy(envCards = s.envCards.filterNot { it.id == id }) }
    }

    fun testGitHubPat(pat: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val res = githubClient.testPat(pat)
            res.fold(
                onSuccess = { info -> onResult(true, info) },
                onFailure = { e -> onResult(false, e.message ?: "Failed") }
            )
        }
    }

    fun updateTool(updatedTool: ToolConfig) {
        updateSettings { s ->
            val exists = s.tools.any { it.id == updatedTool.id }
            val next = if (exists) {
                s.tools.map { if (it.id == updatedTool.id) updatedTool else it }
            } else {
                s.tools + updatedTool
            }
            s.copy(tools = next)
        }
    }

    fun deleteCustomTool(toolId: String) {
        updateSettings { s ->
            s.copy(tools = s.tools.filterNot { it.id == toolId && it.category == ToolCategory.CUSTOM_HTTP })
        }
    }

    fun resetAllSettings() {
        val fresh = AppSettings(onboardingCompleted = true)
        settingsStore.save(fresh)
        _uiState.update { it.copy(settings = fresh, statusBanner = "Settings reset to defaults") }
    }
}
