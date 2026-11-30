package com.wusper.code.data.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class AppLanguage(val code: String, val displayName: String) {
    ZH_TW("zh-TW", "繁體中文"),
    ZH_CN("zh-CN", "简体中文"),
    EN("en", "English")
}

@Serializable
enum class ThemeMode {
    LIGHT,
    DARK,
    AMOLED,
    SYSTEM
}

@Serializable
enum class PermissionLevel {
    ALWAYS_REVIEW,   // 一律審查
    AUTO_REVIEW,     // 自動審查（臨時獨立 AI 審查）
    WORKSPACE_FULL,  // 工作區內全權
    FULL_ACCESS      // 完全權限
}

@Serializable
enum class FailureAction {
    TRY_FIX, // 嘗試解決
    STOP,    // 停止
    ASK      // 詢問用戶
}

@Serializable
enum class ThinkingEffort(val apiValue: String) {
    OFF("none"),
    LOW("low"),
    MEDIUM("medium"),
    HIGH("high"),
    MAX("xhigh")
}

@Serializable
enum class WorkspaceMode {
    APP_PRIVATE,     // App 私有目錄工作區
    DEVICE_STORAGE   // 裝置儲存空間目錄工作區
}

@Serializable
enum class ApiProtocol {
    OPENAI_COMPATIBLE,
    ANTHROPIC
}

@Serializable
data class ProviderPreset(
    val id: String,
    val name: String,
    val baseUrl: String,
    val docsUrl: String,
    val defaultModel: String,
    val protocol: ApiProtocol = ApiProtocol.OPENAI_COMPATIBLE,
    val supportsReasoningEffort: Boolean = true
)

object ProviderPresets {
    val all = listOf(
        ProviderPreset(
            id = "openai",
            name = "OpenAI",
            baseUrl = "https://api.openai.com/v1",
            docsUrl = "https://platform.openai.com/api-keys",
            defaultModel = "gpt-4.1"
        ),
        ProviderPreset(
            id = "deepseek",
            name = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            docsUrl = "https://platform.deepseek.com/api_keys",
            defaultModel = "deepseek-reasoner"
        ),
        ProviderPreset(
            id = "anthropic",
            name = "Anthropic",
            baseUrl = "https://api.anthropic.com/v1",
            docsUrl = "https://console.anthropic.com/settings/keys",
            defaultModel = "claude-sonnet-4-20250514",
            protocol = ApiProtocol.ANTHROPIC
        ),
        ProviderPreset(
            id = "gemini",
            name = "Google Gemini",
            baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
            docsUrl = "https://aistudio.google.com/apikey",
            defaultModel = "gemini-2.5-pro"
        ),
        ProviderPreset(
            id = "openrouter",
            name = "OpenRouter",
            baseUrl = "https://openrouter.ai/api/v1",
            docsUrl = "https://openrouter.ai/keys",
            defaultModel = "deepseek/deepseek-r1"
        ),
        ProviderPreset(
            id = "xai",
            name = "xAI (Grok)",
            baseUrl = "https://api.x.ai/v1",
            docsUrl = "https://console.x.ai/",
            defaultModel = "grok-3"
        ),
        ProviderPreset(
            id = "groq",
            name = "Groq",
            baseUrl = "https://api.groq.com/openai/v1",
            docsUrl = "https://console.groq.com/keys",
            defaultModel = "llama-3.3-70b-versatile"
        ),
        ProviderPreset(
            id = "ollama",
            name = "Ollama (Local)",
            baseUrl = "http://127.0.0.1:11434/v1",
            docsUrl = "https://ollama.com/",
            defaultModel = "qwen2.5-coder:14b"
        ),
        ProviderPreset(
            id = "custom",
            name = "Custom Endpoint",
            baseUrl = "https://",
            docsUrl = "",
            defaultModel = ""
        )
    )

    fun byId(id: String): ProviderPreset = all.firstOrNull { it.id == id } ?: all.last()
}

@Serializable
enum class ToolCategory {
    BUILTIN,
    GOOGLE_DRIVE,
    GITHUB,
    WEB_SEARCH,
    CUSTOM_HTTP
}

@Serializable
data class ToolConfig(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val category: ToolCategory,
    val enabled: Boolean = false,
    val endpointUrl: String = "",
    val apiKeyOrToken: String = "",
    val extraParam1: String = "",
    val extraParam2: String = ""
)

object DefaultTools {
    fun create(): List<ToolConfig> = listOf(
        ToolConfig(
            id = "builtin_linux",
            name = "Local Linux Shell",
            description = "Execute local Linux shell commands via <run> (sandboxed to workspace unless Full Access).",
            category = ToolCategory.BUILTIN,
            enabled = true
        ),
        ToolConfig(
            id = "builtin_fs",
            name = "Workspace File Ops",
            description = "Fast structured <read>, <write>, and <edit> file tools inside workspace.",
            category = ToolCategory.BUILTIN,
            enabled = true
        ),
        ToolConfig(
            id = "builtin_network",
            name = "Network & Web Fetch",
            description = "Allow <fetch> HTTP requests and networked shell commands.",
            category = ToolCategory.BUILTIN,
            enabled = true
        ),
        ToolConfig(
            id = "builtin_subagent",
            name = "Subagent Spawner",
            description = "Spawn isolated child agents via <subagent> for parallel research or coding.",
            category = ToolCategory.BUILTIN,
            enabled = true
        ),
        ToolConfig(
            id = "google_drive",
            name = "Google Drive",
            description = "Search, list, read, and upload files in Google Drive via OAuth Access Token.",
            category = ToolCategory.GOOGLE_DRIVE,
            enabled = false,
            endpointUrl = "https://www.googleapis.com/drive/v3"
        ),
        ToolConfig(
            id = "github",
            name = "GitHub",
            description = "Access repositories, issues, code search, and commits via Personal Access Token.",
            category = ToolCategory.GITHUB,
            enabled = false,
            endpointUrl = "https://api.github.com"
        ),
        ToolConfig(
            id = "web_search",
            name = "Web Search (Tavily / Brave)",
            description = "Real-time web search for up-to-date docs and answers.",
            category = ToolCategory.WEB_SEARCH,
            enabled = false,
            endpointUrl = "https://api.tavily.com/search"
        )
    )
}

@Serializable
enum class AttachmentType {
    IMAGE,
    FILE,
    SOURCE_WORKSPACE,
    SOURCE_URL,
    SOURCE_TOOL
}

@Serializable
data class AttachmentItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: AttachmentType,
    val uriOrPath: String,
    val mimeType: String = "application/octet-stream",
    val previewText: String = "",
    val sizeBytes: Long = 0L
)

@Serializable
data class EnvProfileCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val content: String
)

@Serializable
data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val language: AppLanguage = AppLanguage.ZH_TW,
    val agentResponseLanguage: String = "auto",
    val use24HourClock: Boolean = true,

    // 1. Model & API
    val providerId: String = "deepseek",
    val apiBaseUrl: String = "https://api.deepseek.com/v1",
    val apiKey: String = "",
    val apiProtocol: ApiProtocol = ApiProtocol.OPENAI_COMPATIBLE,
    val selectedModel: String = "deepseek-reasoner",
    val cachedModels: List<String> = listOf("deepseek-reasoner", "deepseek-chat"),
    val thinkingEffort: ThinkingEffort = ThinkingEffort.HIGH,
    val temperature: Float = 0.2f,
    val topP: Float = 0.95f,
    val frequencyPenalty: Float = 0.0f,
    val presencePenalty: Float = 0.0f,
    val maxOutputTokens: Int = 8192,
    val requestTimeoutSeconds: Int = 300,
    val maxApiRetries: Int = 2,
    val organizationId: String = "",
    val customHeadersRaw: String = "",
    val fallbackModel: String = "",

    // 2. Workspace & Linux Environment
    val workspaceMode: WorkspaceMode = WorkspaceMode.APP_PRIVATE,
    val customWorkspaceUri: String = "",
    val customWorkspaceDisplayPath: String = "",
    val shellBinaryPath: String = "/system/bin/sh",
    val commandTimeoutSeconds: Int = 300,
    val maxCommandOutputChars: Int = 32000,
    val customEnvVarsRaw: String = "LANG=en_US.UTF-8\nTERM=xterm-256color",
    val httpProxyUrl: String = "",
    val networkAccessEnabled: Boolean = true,
    val includeWorkspaceTreeInContext: Boolean = true,
    val workspaceTreeMaxDepth: Int = 3,
    val includeLinuxDiagnosticsInContext: Boolean = true,

    // 3. Agent Harness & Failure Policies
    val permissionLevel: PermissionLevel = PermissionLevel.AUTO_REVIEW,
    val autoReviewerModelOverride: String = "",
    val saveCodeToWorkspaceInsteadOfReply: Boolean = true,
    val onMissingRuntime: FailureAction = FailureAction.TRY_FIX,
    val onPermissionDenied: FailureAction = FailureAction.ASK,
    val onNetworkError: FailureAction = FailureAction.TRY_FIX,
    val onCommandFailed: FailureAction = FailureAction.TRY_FIX,
    val onAmbiguousOrRisky: FailureAction = FailureAction.ASK,
    val onStepLimitApproaching: FailureAction = FailureAction.ASK,
    val maxAgentSteps: Int = 120,
    val autoContinueWithoutDone: Boolean = true,
    val subagentMaxDepth: Int = 2,
    val subagentModelOverride: String = "",
    val contextWindowTokens: Int = 128000,
    val autoCompactThresholdPercent: Int = 80,
    val safeCommandsWhitelist: String = "ls,pwd,cat,head,tail,wc,grep,find,stat,echo,printf,uname,whoami,date,env,which,file,du,df,git status,git log,git diff,git branch",
    val blockedCommandsBlacklist: String = "rm -rf /,mkfs,dd if=/dev/zero,reboot,shutdown",
    val customSystemPrompt: String = "",
    val userMemoryNotes: String = "",

    // 4. Appearance & Background
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val customBackgroundPath: String = "",
    val backgroundOpacity: Float = 0.35f,
    val backgroundScrim: Float = 0.25f,
    val backgroundBlurRadius: Float = 0f,
    val uiFontScale: Float = 1.0f,
    val codeFontSizeSp: Float = 13f,
    val sidebarWidthFraction: Float = 0.25f,
    val inputHorizontalMarginFraction: Float = 0.15f,
    val messageMaxWidthDp: Int = 920,
    val compactMessageDensity: Boolean = false,
    val showStreamingCursor: Boolean = true,
    val autoExpandThinking: Boolean = false,
    val autoExpandWorking: Boolean = false,
    val autoExpandRunOutput: Boolean = true,
    val showModelBadgeOnReplies: Boolean = true,
    val showTimestampsOnMessages: Boolean = false,
    val showQuickStarterPrompts: Boolean = true,
    val keepScreenOnWhileRunning: Boolean = true,

    // 5. Input & Interaction
    val enterKeySendsOnHardwareKeyboard: Boolean = true,
    val autoScrollWhileStreaming: Boolean = true,
    val enableMidRunInjection: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val askWebViewMaxHeightDp: Int = 360,

    // 6. Notifications & Feedback
    val notifyOnTaskComplete: Boolean = true,
    val notifyOnApprovalNeeded: Boolean = true,
    val subtleCompletionVibration: Boolean = true,

    // 7. Security & Privacy
    val redactSecretsFromToolOutput: Boolean = true,
    val secureScreenFlag: Boolean = false,
    val ephemeralSessionsByDefault: Boolean = false,

    // 8. Developer & Diagnostics
    val debugShowRawXmlBlocks: Boolean = false,
    val showTokenEstimateBadge: Boolean = true,
    val verboseSseLogging: Boolean = false,

    // Tools
    // 9. Token Efficiency, ENV Cards & Dedicated GitHub Integration
    val tokenSaverMode: Boolean = true,
    val envCards: List<EnvProfileCard> = emptyList(),
    val githubPat: String = "",
    val githubDefaultOwner: String = "",
    val githubDefaultBranch: String = "main",

    // Tools
    val tools: List<ToolConfig> = DefaultTools.create()
)
