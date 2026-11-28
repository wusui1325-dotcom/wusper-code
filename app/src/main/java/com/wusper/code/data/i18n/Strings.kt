package com.wusper.code.data.i18n

import com.wusper.code.data.model.*

interface AppStrings {
    val appName: String
    val tagline: String
    val newSession: String
    val toolsManager: String
    val settings: String
    val conversationHistory: String
    val noConversations: String
    val searchHistory: String
    val inputPlaceholder: String
    val injectPlaceholder: String
    val send: String
    val inject: String
    val injectedBadge: String
    val stop: String
    val attachMedia: String
    val attachFile: String
    val addSource: String
    val addSourceUrl: String
    val addSourceWorkspace: String
    val addSourceClipboard: String
    val accessPermission: String
    val permAlwaysReview: String
    val permAutoReview: String
    val permWorkspaceFull: String
    val permFullAccess: String
    val permAlwaysReviewDesc: String
    val permAutoReviewDesc: String
    val permWorkspaceFullDesc: String
    val permFullAccessDesc: String
    val modelAndEffort: String
    val thinkingEffort: String
    val refreshModels: String
    val fetchingModels: String
    val searchModels: String
    val noModelsFound: String
    val thinking: String
    val working: String
    val commandRun: String
    val subagent: String
    val askPrompt: String
    val askFallbackPlaceholder: String
    val actionRead: String
    val actionWrite: String
    val actionEdit: String
    val actionFetch: String
    val actionTool: String
    val actionGeneric: String
    val approve: String
    val reject: String
    val running: String
    val completed: String
    val rejected: String
    val failed: String
    val awaitingApproval: String
    val back: String
    val next: String
    val finish: String
    val skip: String
    val save: String
    val cancel: String
    val delete: String
    val clear: String
    val remove: String
    val pin: String
    val unpin: String
    val copy: String
    val testConnection: String
    val connectionOk: String
    val connectionFailed: String
    val modelsCountUnit: String
    // Onboarding
    val onboardWelcomeTitle: String
    val onboardWelcomeSubtitle: String
    val onboardLangTitle: String
    val onboardByokTitle: String
    val onboardByokSubtitle: String
    val onboardProvider: String
    val onboardEndpointPreview: String
    val onboardApiKey: String
    val onboardWorkspaceTitle: String
    val onboardWorkspaceSubtitle: String
    val onboardPrivateWs: String
    val onboardPrivateWsDesc: String
    val onboardDeviceWs: String
    val onboardDeviceWsDesc: String
    val onboardPickFolder: String
    val onboardPermTitle: String
    val onboardPermSubtitle: String
    val onboardThemeTitle: String
    val onboardThemeSubtitle: String
    val uploadBackgroundImage: String
    // Settings Categories
    val catModelApi: String
    val catAgentHarness: String
    val catLinuxWorkspace: String
    val catAppearance: String
    val catInputInteraction: String
    val catNotifications: String
    val catSecurityPrivacy: String
    val catLanguage: String
    val catDataPrivacy: String
    val catDeveloper: String
    val catAbout: String
    // Settings — Model & API
    val cardApiProvider: String
    val labelBaseUrl: String
    val labelApiKeyByok: String
    val labelOrgId: String
    val cardModelSampling: String
    val labelActiveModel: String
    val labelFallbackModel: String
    val labelTemperature: String
    val labelTopP: String
    val labelFreqPenalty: String
    val labelPresPenalty: String
    val labelMaxOutputTokens: String
    val labelRequestTimeout: String
    val labelAutoRetry: String
    val labelCustomHeaders: String
    // Settings — Agent Harness
    val cardPermPolicies: String
    val labelSafeWhitelist: String
    val labelBlockedBlacklist: String
    val cardLoopContext: String
    val swAutoContinueTitle: String
    val swAutoContinueSub: String
    val labelMaxSteps: String
    val labelSubagentDepth: String
    val labelContextWindow: String
    val labelAutoCompact: String
    val swInjectTreeTitle: String
    val swInjectTreeSub: String
    val labelTreeDepth: String
    val swInjectDiagTitle: String
    val swInjectDiagSub: String
    val labelSubagentModel: String
    val cardMemoryPrompt: String
    val labelUserMemory: String
    val labelCustomSystemPrompt: String
    // Settings — Linux & Workspace
    val cardWorkspaceStorage: String
    val labelActivePath: String
    val btnClearWorkspaceTemp: String
    val toastClearedTemp: String
    val cardLinuxShell: String
    val swNetworkAccessTitle: String
    val swNetworkAccessSub: String
    val labelShellBinary: String
    val labelHttpProxy: String
    val labelCommandTimeout: String
    val labelMaxOutputChars: String
    val labelEnvVars: String
    val btnRefreshDiagnostics: String
    // Settings — Appearance
    val cardMonoTheme: String
    val cardMainBg: String
    val btnUploadBg: String
    val labelBgOpacity: String
    val labelBgScrim: String
    val labelBgBlur: String
    val cardTabletLayout: String
    val labelSidebarWidth: String
    val labelInputMargin: String
    val labelMessageMaxWidth: String
    val labelUiFontScale: String
    val labelCodeFontSize: String
    val swCompactDensityTitle: String
    val swCompactDensitySub: String
    val swQuickStartersTitle: String
    val swQuickStartersSub: String
    val swModelBadgeTitle: String
    val swModelBadgeSub: String
    val swTimestampsTitle: String
    val swTimestampsSub: String
    val swStreamCursorTitle: String
    val swStreamCursorSub: String
    val swAutoExpandThinkTitle: String
    val swAutoExpandThinkSub: String
    val swAutoExpandWorkTitle: String
    val swAutoExpandWorkSub: String
    val swAutoExpandRunTitle: String
    val swAutoExpandRunSub: String
    val swKeepScreenOnTitle: String
    val swKeepScreenOnSub: String
    // Settings — Input & Interaction
    val cardInputKeyboard: String
    val swEnterSendsTitle: String
    val swEnterSendsSub: String
    val swMidRunInjectTitle: String
    val swMidRunInjectSub: String
    val swAutoScrollTitle: String
    val swAutoScrollSub: String
    val swHapticTitle: String
    val swHapticSub: String
    val labelAskMaxHeight: String
    // Settings — Notifications
    val cardNotifications: String
    val swNotifyCompleteTitle: String
    val swNotifyCompleteSub: String
    val swNotifyApprovalTitle: String
    val swNotifyApprovalSub: String
    val swCompletionVibTitle: String
    val swCompletionVibSub: String
    // Settings — Security & Privacy
    val cardSecurity: String
    val swRedactSecretsTitle: String
    val swRedactSecretsSub: String
    val swSecureScreenTitle: String
    val swSecureScreenSub: String
    val swEphemeralTitle: String
    val swEphemeralSub: String
    // Settings — Language
    val cardInterfaceLang: String
    val cardAgentLang: String
    val langAutoMatch: String
    val sw24hClockTitle: String
    val sw24hClockSub: String
    // Settings — Backup & Storage
    val cardPrivateStorage: String
    val labelSavedSessionsFmt: String
    val btnCopySessionsJson: String
    val toastSessionsCopied: String
    val btnClearAllHistory: String
    val dialogClearHistoryTitle: String
    val dialogClearHistoryBody: String
    val cardBackupRestore: String
    val btnExportConfigNoKeys: String
    val toastConfigCopied: String
    val btnImportConfigJson: String
    val dialogImportTitle: String
    val dialogImportHint: String
    val toastConfigImported: String
    val toastInvalidJson: String
    val cardOnboardingReset: String
    val btnRerunOnboarding: String
    val btnResetAllSettings: String
    // Settings — Developer
    val cardDevDiag: String
    val swRawXmlTitle: String
    val swRawXmlSub: String
    val swTokenEstTitle: String
    val swTokenEstSub: String
    val swVerboseSseTitle: String
    val swVerboseSseSub: String
    val btnInspectPrompt: String
    val dialogPromptTitle: String
    val toastPromptCopied: String
    // Settings — About
    val labelVersionMeta: String
    val labelReleaseSigning: String
    val labelSupportedTags: String
    val supportedTagsDesc: String
    // Tools Manager
    val toolsSubtitle: String
    val builtinCapabilities: String
    val externalIntegrations: String
    val addCustomTool: String
    val connectedBadge: String
    val configure: String
    val dialogCustomToolTitle: String
    val labelToolName: String
    val labelToolDesc: String
    val labelToolEndpoint: String
    val labelDriveToken: String
    val labelGithubPat: String
    val labelGenericApiKey: String
    val labelDriveFolderId: String
    val labelGithubRepo: String
    val labelAuthHeader: String
    val labelHttpMethod: String
    // Empty State
    val emptyHeroTitle: String
    val emptyHeroSubtitle: String
    val quickPrompt1: String
    val quickPrompt2: String
    val quickPrompt3: String
    val expandWorkProcess: String
    val collapseWorkProcess: String
    val processItemsUnit: String
}

object Localization {
    fun of(lang: AppLanguage): AppStrings = when (lang) {
        AppLanguage.ZH_TW -> zhTw
        AppLanguage.ZH_CN -> zhCn
        AppLanguage.EN -> en
    }

    fun permissionName(lang: AppLanguage, level: PermissionLevel): String {
        val s = of(lang)
        return when (level) {
            PermissionLevel.ALWAYS_REVIEW -> s.permAlwaysReview
            PermissionLevel.AUTO_REVIEW -> s.permAutoReview
            PermissionLevel.WORKSPACE_FULL -> s.permWorkspaceFull
            PermissionLevel.FULL_ACCESS -> s.permFullAccess
        }
    }

    fun permissionDesc(lang: AppLanguage, level: PermissionLevel): String {
        val s = of(lang)
        return when (level) {
            PermissionLevel.ALWAYS_REVIEW -> s.permAlwaysReviewDesc
            PermissionLevel.AUTO_REVIEW -> s.permAutoReviewDesc
            PermissionLevel.WORKSPACE_FULL -> s.permWorkspaceFullDesc
            PermissionLevel.FULL_ACCESS -> s.permFullAccessDesc
        }
    }

    fun effortLabel(lang: AppLanguage, effort: ThinkingEffort): String = when (lang) {
        AppLanguage.ZH_TW -> when (effort) {
            ThinkingEffort.OFF -> "關閉"
            ThinkingEffort.LOW -> "低"
            ThinkingEffort.MEDIUM -> "中"
            ThinkingEffort.HIGH -> "高"
            ThinkingEffort.MAX -> "極致"
        }
        AppLanguage.ZH_CN -> when (effort) {
            ThinkingEffort.OFF -> "关闭"
            ThinkingEffort.LOW -> "低"
            ThinkingEffort.MEDIUM -> "中"
            ThinkingEffort.HIGH -> "高"
            ThinkingEffort.MAX -> "极致"
        }
        AppLanguage.EN -> when (effort) {
            ThinkingEffort.OFF -> "Off"
            ThinkingEffort.LOW -> "Low"
            ThinkingEffort.MEDIUM -> "Medium"
            ThinkingEffort.HIGH -> "High"
            ThinkingEffort.MAX -> "Max"
        }
    }

    fun themeLabel(lang: AppLanguage, mode: ThemeMode): String = when (lang) {
        AppLanguage.ZH_TW -> when (mode) {
            ThemeMode.LIGHT -> "純白淺色"
            ThemeMode.DARK -> "碳黑深色"
            ThemeMode.AMOLED -> "AMOLED 純黑"
            ThemeMode.SYSTEM -> "跟隨系統"
        }
        AppLanguage.ZH_CN -> when (mode) {
            ThemeMode.LIGHT -> "纯白浅色"
            ThemeMode.DARK -> "碳黑深色"
            ThemeMode.AMOLED -> "AMOLED 纯黑"
            ThemeMode.SYSTEM -> "跟随系统"
        }
        AppLanguage.EN -> when (mode) {
            ThemeMode.LIGHT -> "Light"
            ThemeMode.DARK -> "Dark"
            ThemeMode.AMOLED -> "AMOLED"
            ThemeMode.SYSTEM -> "System"
        }
    }

    fun protocolLabel(lang: AppLanguage, protocol: ApiProtocol): String = when (lang) {
        AppLanguage.ZH_TW -> when (protocol) {
            ApiProtocol.OPENAI_COMPATIBLE -> "OpenAI 相容協議"
            ApiProtocol.ANTHROPIC -> "Anthropic 協議"
        }
        AppLanguage.ZH_CN -> when (protocol) {
            ApiProtocol.OPENAI_COMPATIBLE -> "OpenAI 兼容协议"
            ApiProtocol.ANTHROPIC -> "Anthropic 协议"
        }
        AppLanguage.EN -> when (protocol) {
            ApiProtocol.OPENAI_COMPATIBLE -> "OpenAI Compatible"
            ApiProtocol.ANTHROPIC -> "Anthropic"
        }
    }

    fun providerDisplayName(lang: AppLanguage, preset: ProviderPreset): String {
        if (preset.id == "custom") {
            return when (lang) {
                AppLanguage.ZH_TW -> "自訂端點連結"
                AppLanguage.ZH_CN -> "自定义端点链接"
                AppLanguage.EN -> "Custom Endpoint"
            }
        }
        if (preset.id == "ollama") {
            return when (lang) {
                AppLanguage.ZH_TW -> "Ollama（本地）"
                AppLanguage.ZH_CN -> "Ollama（本地）"
                AppLanguage.EN -> "Ollama (Local)"
            }
        }
        return preset.name
    }

    fun toolDisplayName(lang: AppLanguage, tool: ToolConfig): String = when (tool.id) {
        "builtin_linux" -> when (lang) {
            AppLanguage.ZH_TW -> "本地 Linux 命令環境"
            AppLanguage.ZH_CN -> "本地 Linux 命令环境"
            AppLanguage.EN -> "Local Linux Shell"
        }
        "builtin_fs" -> when (lang) {
            AppLanguage.ZH_TW -> "工作區檔案操作"
            AppLanguage.ZH_CN -> "工作区文件操作"
            AppLanguage.EN -> "Workspace File Ops"
        }
        "builtin_network" -> when (lang) {
            AppLanguage.ZH_TW -> "聯網與網頁抓取"
            AppLanguage.ZH_CN -> "联网与网页抓取"
            AppLanguage.EN -> "Network & Web Fetch"
        }
        "builtin_subagent" -> when (lang) {
            AppLanguage.ZH_TW -> "子代理調度器"
            AppLanguage.ZH_CN -> "子代理调度器"
            AppLanguage.EN -> "Subagent Spawner"
        }
        "google_drive" -> "Google Drive"
        "github" -> "GitHub"
        "web_search" -> when (lang) {
            AppLanguage.ZH_TW -> "網頁搜尋（Tavily / Brave）"
            AppLanguage.ZH_CN -> "网页搜索（Tavily / Brave）"
            AppLanguage.EN -> "Web Search (Tavily / Brave)"
        }
        else -> tool.name
    }

    fun toolDisplayDesc(lang: AppLanguage, tool: ToolConfig): String = when (tool.id) {
        "builtin_linux" -> when (lang) {
            AppLanguage.ZH_TW -> "透過 <run> 執行本地 Linux Shell 指令（非完全權限時自動隔離於工作區內）"
            AppLanguage.ZH_CN -> "通过 <run> 执行本地 Linux Shell 命令（非完全权限时自动隔离于工作区内）"
            AppLanguage.EN -> "Execute local Linux shell commands via <run> (sandboxed to workspace unless Full Access)."
        }
        "builtin_fs" -> when (lang) {
            AppLanguage.ZH_TW -> "提供結構化的 <read>、<write>、<edit> 工作區檔案讀寫能力"
            AppLanguage.ZH_CN -> "提供结构化的 <read>、<write>、<edit> 工作区文件读写能力"
            AppLanguage.EN -> "Fast structured <read>, <write>, and <edit> file tools inside workspace."
        }
        "builtin_network" -> when (lang) {
            AppLanguage.ZH_TW -> "允許代理使用 <fetch> 存取網頁 API 及執行聯網命令"
            AppLanguage.ZH_CN -> "允许代理使用 <fetch> 访问网页 API 及执行联网命令"
            AppLanguage.EN -> "Allow <fetch> HTTP requests and networked shell commands."
        }
        "builtin_subagent" -> when (lang) {
            AppLanguage.ZH_TW -> "透過 <subagent> 啟動獨立上下文的子代理處理並行研究或編碼任務"
            AppLanguage.ZH_CN -> "通过 <subagent> 启动独立上下文的子代理处理并行研究或编码任务"
            AppLanguage.EN -> "Spawn isolated child agents via <subagent> for parallel research or coding."
        }
        "google_drive" -> when (lang) {
            AppLanguage.ZH_TW -> "透過 OAuth Access Token 搜尋、列出、讀取並存取 Google Drive 雲端檔案"
            AppLanguage.ZH_CN -> "通过 OAuth Access Token 搜索、列出、读取并访问 Google Drive 云端文件"
            AppLanguage.EN -> "Search, list, read, and access files in Google Drive via OAuth Access Token."
        }
        "github" -> when (lang) {
            AppLanguage.ZH_TW -> "透過 Personal Access Token 存取倉庫、搜尋程式碼與讀取檔案"
            AppLanguage.ZH_CN -> "通过 Personal Access Token 访问仓库、搜索代码与读取文件"
            AppLanguage.EN -> "Access repositories, code search, and files via Personal Access Token."
        }
        "web_search" -> when (lang) {
            AppLanguage.ZH_TW -> "即時網際網路搜尋，讓代理獲取最新文件與資訊"
            AppLanguage.ZH_CN -> "实时互联网搜索，让代理获取最新文档与信息"
            AppLanguage.EN -> "Real-time web search for up-to-date docs and answers."
        }
        else -> tool.description
    }

        private val zhTw: AppStrings = object : AppStrings {
        override val appName = "Wusper Code"
        override val tagline = "Android 平板原生 AI 代理工作台"
        override val newSession = "創建新會話"
        override val toolsManager = "工具管理"
        override val settings = "設置"
        override val conversationHistory = "對話記錄"
        override val noConversations = "尚無對話記錄"
        override val searchHistory = "搜尋會話..."
        override val inputPlaceholder = "輸入任務指令，交給 Wusper Agent 執行..."
        override val injectPlaceholder = "代理運行中 — 輸入內容可立即插入補充..."
        override val send = "送出"
        override val inject = "插入"
        override val injectedBadge = "中途插入"
        override val stop = "停止"
        override val attachMedia = "附加媒體"
        override val attachFile = "附加檔案"
        override val addSource = "添加來源"
        override val addSourceUrl = "網頁連結來源"
        override val addSourceWorkspace = "工作區檔案"
        override val addSourceClipboard = "剪貼簿內容"
        override val accessPermission = "存取權限"
        override val permAlwaysReview = "一律審查"
        override val permAutoReview = "自動審查"
        override val permWorkspaceFull = "工作區內全權"
        override val permFullAccess = "完全權限"
        override val permAlwaysReviewDesc = "所有 Linux 指令與寫入操作均須手動批准"
        override val permAutoReviewDesc = "啟動臨時獨立 AI 安全審查每條指令，高風險項目再交由人工批准"
        override val permWorkspaceFullDesc = "工作區內自由執行，禁止越界存取工作區外路徑"
        override val permFullAccessDesc = "無限制存取裝置檔案系統與 Linux 環境（進階）"
        override val modelAndEffort = "模型與思考強度"
        override val thinkingEffort = "思考強度"
        override val refreshModels = "拉取模型清單"
        override val fetchingModels = "正在獲取服務商模型清單..."
        override val searchModels = "篩選模型名稱..."
        override val noModelsFound = "尚未取得模型清單，請檢查 API Key 或手動輸入"
        override val thinking = "思考過程"
        override val working = "工作進度"
        override val commandRun = "Linux 指令執行"
        override val subagent = "子代理執行"
        override val askPrompt = "代理詢問"
        override val askFallbackPlaceholder = "或在此直接輸入文字回覆..."
        override val actionRead = "讀取檔案"
        override val actionWrite = "寫入檔案"
        override val actionEdit = "編輯檔案"
        override val actionFetch = "聯網抓取"
        override val actionTool = "外部工具"
        override val actionGeneric = "代理操作"
        override val approve = "批准執行"
        override val reject = "拒絕"
        override val running = "執行中"
        override val completed = "已完成"
        override val rejected = "已拒絕"
        override val failed = "失敗"
        override val awaitingApproval = "等待審查"
        override val back = "上一步"
        override val next = "下一步"
        override val finish = "開始使用"
        override val skip = "略過"
        override val save = "儲存"
        override val cancel = "取消"
        override val delete = "刪除"
        override val clear = "清除"
        override val remove = "移除"
        override val pin = "置頂"
        override val unpin = "取消置頂"
        override val copy = "複製"
        override val testConnection = "測試連線並拉取模型"
        override val connectionOk = "連線成功"
        override val connectionFailed = "連線失敗"
        override val modelsCountUnit = "個模型"
        override val onboardWelcomeTitle = "歡迎使用 Wusper Code"
        override val onboardWelcomeSubtitle = "專為 Android 平板打造的現代黑白極簡 AI Agent Harness"
        override val onboardLangTitle = "選擇介面語言"
        override val onboardByokTitle = "配置 API 服務商 (BYOK)"
        override val onboardByokSubtitle = "選擇預設服務商並預覽端點，或自訂任意相容 API 連結"
        override val onboardProvider = "選擇服務商"
        override val onboardEndpointPreview = "端點連結預覽"
        override val onboardApiKey = "API Key / Token"
        override val onboardWorkspaceTitle = "選擇工作區位置"
        override val onboardWorkspaceSubtitle = "AI 代理的本地 Linux 環境預設將在此工作區內運作"
        override val onboardPrivateWs = "App 私有目錄工作區"
        override val onboardPrivateWsDesc = "儲存於應用沙盒內，免額外權限，即時可用且安全隔離"
        override val onboardDeviceWs = "裝置儲存空間目錄"
        override val onboardDeviceWsDesc = "掛載裝置上的自訂資料夾，方便與其他 App 或 Git 專案共享"
        override val onboardPickFolder = "選擇資料夾"
        override val onboardPermTitle = "預設存取權限與聯網"
        override val onboardPermSubtitle = "決定代理執行本地 Linux 指令時的審查策略"
        override val onboardThemeTitle = "視覺風格與個人化"
        override val onboardThemeSubtitle = "挑選黑白平面主題，或為空曠主畫面設定背景"
        override val uploadBackgroundImage = "上傳主畫面背景圖片"
        override val catModelApi = "模型與 API"
        override val catAgentHarness = "代理引擎"
        override val catLinuxWorkspace = "Linux 與工作區"
        override val catAppearance = "外觀與背景"
        override val catInputInteraction = "輸入與互動"
        override val catNotifications = "通知與回饋"
        override val catSecurityPrivacy = "安全與隱私"
        override val catLanguage = "語言與地區"
        override val catDataPrivacy = "資料、備份與儲存"
        override val catDeveloper = "開發者與診斷"
        override val catAbout = "關於與開源"
        override val cardApiProvider = "API 服務商與端點設定"
        override val labelBaseUrl = "端點基礎連結 (Base URL)"
        override val labelApiKeyByok = "API 金鑰 (BYOK)"
        override val labelOrgId = "組織 / 專案 ID（選填）"
        override val cardModelSampling = "模型、推理與取樣參數"
        override val labelActiveModel = "目前使用模型 ID"
        override val labelFallbackModel = "備援模型 ID（選填）"
        override val labelTemperature = "溫度 (Temperature)"
        override val labelTopP = "核取樣 (Top-P)"
        override val labelFreqPenalty = "頻率懲罰 (Frequency Penalty)"
        override val labelPresPenalty = "存在懲罰 (Presence Penalty)"
        override val labelMaxOutputTokens = "最大輸出 Token 數"
        override val labelRequestTimeout = "API 請求逾時（秒）"
        override val labelAutoRetry = "429 / 5xx 自動重試次數"
        override val labelCustomHeaders = "自訂 HTTP 標頭（每行一組 Header: Value）"
        override val cardPermPolicies = "存取權限與指令安全策略"
        override val labelSafeWhitelist = "自動審查安全唯讀白名單（逗號分隔）"
        override val labelBlockedBlacklist = "強制攔截危險指令黑名單（逗號分隔）"
        override val cardLoopContext = "自主循環、上下文與子代理"
        override val swAutoContinueTitle = "未輸出 <done> 時自動續行"
        override val swAutoContinueSub = "只要代理尚未發出 <done> 訊號，即允許連續執行後續步驟"
        override val labelMaxSteps = "單次任務最大自動續行步數"
        override val labelSubagentDepth = "子代理最大遞迴深度"
        override val labelContextWindow = "上下文視窗上限（Tokens）"
        override val labelAutoCompact = "自動上下文壓縮門檻"
        override val swInjectTreeTitle = "自動注入工作區檔案樹"
        override val swInjectTreeSub = "在系統提示中提供目前工作區的目錄結構快照"
        override val labelTreeDepth = "檔案樹掃描深度"
        override val swInjectDiagTitle = "自動注入 Linux 環境診斷"
        override val swInjectDiagSub = "讓代理即時掌握系統架構、Shell 與可用命令工具"
        override val labelSubagentModel = "子代理專用模型覆寫（留空則與主模型相同）"
        override val cardMemoryPrompt = "持久記憶與自訂系統提示"
        override val labelUserMemory = "持久使用者記憶與編碼偏好規則"
        override val labelCustomSystemPrompt = "自訂系統提示詞附加段落"
        override val cardWorkspaceStorage = "工作區儲存位置"
        override val labelActivePath = "目前工作區路徑："
        override val btnClearWorkspaceTemp = "清理工作區暫存與附件快取"
        override val toastClearedTemp = "已清理 %d 個暫存項目"
        override val cardLinuxShell = "本地 Linux Shell 與聯網環境"
        override val swNetworkAccessTitle = "允許代理聯網存取"
        override val swNetworkAccessSub = "啟用 <fetch>、外部工具連接與聯網 Shell 指令"
        override val labelShellBinary = "Shell 執行檔路徑"
        override val labelHttpProxy = "HTTP / SOCKS 代理位址（選填）"
        override val labelCommandTimeout = "單次指令逾時（秒）"
        override val labelMaxOutputChars = "指令輸出最大字元數"
        override val labelEnvVars = "自訂環境變數（每行 KEY=VALUE）"
        override val btnRefreshDiagnostics = "重新偵測 Linux 環境診斷"
        override val cardMonoTheme = "黑白平面主題"
        override val cardMainBg = "主畫面自訂背景"
        override val btnUploadBg = "上傳背景圖片"
        override val labelBgOpacity = "背景圖片不透明度"
        override val labelBgScrim = "背景遮罩壓暗程度"
        override val labelBgBlur = "背景高斯模糊半徑"
        override val cardTabletLayout = "平板佈局與排版細節"
        override val labelSidebarWidth = "左側選單寬度比例"
        override val labelInputMargin = "底部輸入框兩側留白比例"
        override val labelMessageMaxWidth = "對話內容區最大寬度"
        override val labelUiFontScale = "介面字體縮放倍率"
        override val labelCodeFontSize = "程式碼字體大小"
        override val swCompactDensityTitle = "緊湊對話排布密度"
        override val swCompactDensitySub = "縮小訊息間距，適合長時間程式碼審閱"
        override val swQuickStartersTitle = "留白主畫面顯示快速範例"
        override val swQuickStartersSub = "在新會話空白畫面上顯示可點擊的快速任務建議"
        override val swModelBadgeTitle = "在回覆中顯示模型標籤"
        override val swModelBadgeSub = "標註該輪代理回覆所使用的模型名稱"
        override val swTimestampsTitle = "顯示訊息時間戳記"
        override val swTimestampsSub = "在對話氣泡旁顯示送出與完成時間"
        override val swStreamCursorTitle = "顯示串流輸出游標"
        override val swStreamCursorSub = "在 <reply> 串流輸出時顯示動態方塊游標"
        override val swAutoExpandThinkTitle = "自動展開 <thinking> 區塊"
        override val swAutoExpandThinkSub = "預設隱藏收合，開啟後將自動展開思考過程"
        override val swAutoExpandWorkTitle = "自動展開 <working> 區塊"
        override val swAutoExpandWorkSub = "預設隱藏收合，開啟後將自動展開工作進度"
        override val swAutoExpandRunTitle = "預設展開 <run> 指令輸出"
        override val swAutoExpandRunSub = "自動顯示本地 Linux 命令的執行結果"
        override val swKeepScreenOnTitle = "代理運行時保持螢幕常亮"
        override val swKeepScreenOnSub = "防止平板在長時間自主執行任務途中自動休眠"
        override val cardInputKeyboard = "輸入框與平板實體鍵盤"
        override val swEnterSendsTitle = "實體鍵盤按 Enter 直接送出"
        override val swEnterSendsSub = "外接鍵盤時 Enter 送出、Shift+Enter 換行"
        override val swMidRunInjectTitle = "啟用運行中插入／補充指令"
        override val swMidRunInjectSub = "代理執行期間輸入文字時，停止鍵將動態轉為送出以中途插入"
        override val swAutoScrollTitle = "串流輸出時自動捲動到底部"
        override val swAutoScrollSub = "即時跟隨最新輸出的代理內容"
        override val swHapticTitle = "觸覺震動回饋"
        override val swHapticSub = "點擊選單與批准指令時提供細微震動提示"
        override val labelAskMaxHeight = "HTML <ask> 互動卡片最大高度"
        override val cardNotifications = "代理通知與提醒"
        override val swNotifyCompleteTitle = "任務完成時提醒"
        override val swNotifyCompleteSub = "當長任務輸出 <done> 結束時發出提示"
        override val swNotifyApprovalTitle = "需要審查或互動時提醒"
        override val swNotifyApprovalSub = "當代理暫停等待批准 <run> 或回覆 <ask> 時提醒"
        override val swCompletionVibTitle = "完成時短震動提示"
        override val swCompletionVibSub = "任務結束時給予輕微震動回饋"
        override val cardSecurity = "隱私保護與金鑰遮蔽"
        override val swRedactSecretsTitle = "自動遮蔽指令輸出中的金鑰"
        override val swRedactSecretsSub = "在將 stdout 回傳給模型前，自動遮蔽 API Key、PAT 與 Bearer Token"
        override val swSecureScreenTitle = "防止截圖與多工預覽外洩"
        override val swSecureScreenSub = "啟用 Android FLAG_SECURE 保護整個應用程式畫面"
        override val swEphemeralTitle = "預設使用無痕會話模式"
        override val swEphemeralSub = "對話僅保留於記憶體中，不寫入 App 私有磁碟"
        override val cardInterfaceLang = "應用程式介面語言"
        override val cardAgentLang = "代理預設回覆語言與時間格式"
        override val langAutoMatch = "自動（跟隨使用者輸入語言）"
        override val sw24hClockTitle = "使用 24 小時制時間格式"
        override val sw24hClockSub = "在對話記錄與訊息中採用 24 小時制顯示"
        override val cardPrivateStorage = "App 私有對話記錄儲存"
        override val labelSavedSessionsFmt = "已儲存會話：%d 筆（佔用私有空間 %.1f KB）"
        override val btnCopySessionsJson = "複製全部會話 JSON"
        override val toastSessionsCopied = "已複製全部會話 JSON"
        override val btnClearAllHistory = "清除全部對話記錄"
        override val dialogClearHistoryTitle = "確定要清除全部對話記錄？"
        override val dialogClearHistoryBody = "這將永久刪除儲存於 App 私有目錄中的所有歷史會話且無法復原。"
        override val cardBackupRestore = "設定檔備份與還原"
        override val btnExportConfigNoKeys = "匯出設定 JSON（不含金鑰）"
        override val toastConfigCopied = "已複製去敏設定 JSON"
        override val btnImportConfigJson = "匯入設定 JSON"
        override val dialogImportTitle = "匯入 Wusper Code 設定 JSON"
        override val dialogImportHint = "貼上先前匯出的設定 JSON 內容..."
        override val toastConfigImported = "設定已成功匯入"
        override val toastInvalidJson = "JSON 格式無效，請檢查後重試"
        override val cardOnboardingReset = "引導與重設"
        override val btnRerunOnboarding = "重新進入初次使用引導"
        override val btnResetAllSettings = "重設所有設定為預設值"
        override val cardDevDiag = "代理引擎除錯與診斷"
        override val swRawXmlTitle = "顯示原始 XML 標籤除錯視圖"
        override val swRawXmlSub = "檢視原始協議標籤邊界以利除錯自訂提示詞"
        override val swTokenEstTitle = "顯示上下文 Token 估算"
        override val swTokenEstSub = "在介面上顯示約略的上下文 Token 消耗量"
        override val swVerboseSseTitle = "詳細 SSE 串流日誌"
        override val swVerboseSseSub = "將原始串流封包記錄至 Android Logcat 供開發檢視"
        override val btnInspectPrompt = "預覽目前即時系統提示詞"
        override val dialogPromptTitle = "即時代理系統提示詞預覽"
        override val toastPromptCopied = "已複製系統提示詞"
        override val labelVersionMeta = "版本 %s（Build %d）· MIT 開源授權"
        override val labelReleaseSigning = "發行簽章：固定 PKCS12 Keystore（wusper-code-release）"
        override val labelSupportedTags = "支援的代理串流標籤協議："
        override val supportedTagsDesc = "<thinking>、<working>、<reply>、<run>、<subagent>、<ask>（HTML WebView）、<read>、<write>、<edit>、<fetch>、<tool>、<done>（結束訊號，內容自動銷毀）"
        override val toolsSubtitle = "管理代理的本地能力與外部服務連接（如 Google Drive、GitHub、MCP）"
        override val builtinCapabilities = "內建核心能力"
        override val externalIntegrations = "外部工具連接"
        override val addCustomTool = "新增自訂 HTTP / MCP 工具"
        override val connectedBadge = "已連接"
        override val configure = "配置"
        override val dialogCustomToolTitle = "自訂 HTTP / MCP 工具"
        override val labelToolName = "工具名稱"
        override val labelToolDesc = "提供給代理的功能說明"
        override val labelToolEndpoint = "端點連結 (Endpoint URL)"
        override val labelDriveToken = "Google Drive OAuth Access Token"
        override val labelGithubPat = "GitHub 個人存取權杖 (PAT)"
        override val labelGenericApiKey = "API Key / Bearer Token"
        override val labelDriveFolderId = "預設資料夾 ID（選填）"
        override val labelGithubRepo = "預設 owner/repo（選填）"
        override val labelAuthHeader = "驗證標頭名稱（如 Authorization）"
        override val labelHttpMethod = "HTTP 方法（GET / POST）"
        override val emptyHeroTitle = "Wusper Code"
        override val emptyHeroSubtitle = "本地 Linux 執行 · 多標籤串流代理 · 子代理協作"
        override val quickPrompt1 = "檢查目前工作區結構與系統環境"
        override val quickPrompt2 = "建立一個 Python 腳本並執行測試"
        override val quickPrompt3 = "啟動子代理分析專案並以互動表單詢問我"
        override val expandWorkProcess = "展開工作過程"
        override val collapseWorkProcess = "收起工作過程"
        override val processItemsUnit = "項"
    }

        private val zhCn: AppStrings = object : AppStrings {
        override val appName = "Wusper Code"
        override val tagline = "Android 平板原生 AI 代理工作台"
        override val newSession = "创建新会话"
        override val toolsManager = "工具管理"
        override val settings = "设置"
        override val conversationHistory = "对话记录"
        override val noConversations = "暂无对话记录"
        override val searchHistory = "搜索会话..."
        override val inputPlaceholder = "输入任务指令，交给 Wusper Agent 执行..."
        override val injectPlaceholder = "代理运行中 — 输入内容可立即插入补充..."
        override val send = "发送"
        override val inject = "插入"
        override val injectedBadge = "中途插入"
        override val stop = "停止"
        override val attachMedia = "附加媒体"
        override val attachFile = "附加文件"
        override val addSource = "添加来源"
        override val addSourceUrl = "网页链接来源"
        override val addSourceWorkspace = "工作区文件"
        override val addSourceClipboard = "剪贴板内容"
        override val accessPermission = "访问权限"
        override val permAlwaysReview = "一律审查"
        override val permAutoReview = "自动审查"
        override val permWorkspaceFull = "工作区内全权"
        override val permFullAccess = "完全权限"
        override val permAlwaysReviewDesc = "所有 Linux 命令与写入操作均需手动批准"
        override val permAutoReviewDesc = "启动临时独立 AI 安全审查每条命令，高风险项目再交由人工批准"
        override val permWorkspaceFullDesc = "工作区内自由执行，禁止越界访问工作区外路径"
        override val permFullAccessDesc = "无限制访问设备文件系统与 Linux 环境（高级）"
        override val modelAndEffort = "模型与思考强度"
        override val thinkingEffort = "思考强度"
        override val refreshModels = "拉取模型列表"
        override val fetchingModels = "正在获取服务商模型列表..."
        override val searchModels = "筛选模型名称..."
        override val noModelsFound = "尚未获取模型列表，请检查 API Key 或手动输入"
        override val thinking = "思考过程"
        override val working = "工作进度"
        override val commandRun = "Linux 命令执行"
        override val subagent = "子代理执行"
        override val askPrompt = "代理询问"
        override val askFallbackPlaceholder = "或在此直接输入文字回复..."
        override val actionRead = "读取文件"
        override val actionWrite = "写入文件"
        override val actionEdit = "编辑文件"
        override val actionFetch = "联网抓取"
        override val actionTool = "外部工具"
        override val actionGeneric = "代理操作"
        override val approve = "批准执行"
        override val reject = "拒绝"
        override val running = "执行中"
        override val completed = "已完成"
        override val rejected = "已拒绝"
        override val failed = "失败"
        override val awaitingApproval = "等待审查"
        override val back = "上一步"
        override val next = "下一步"
        override val finish = "开始使用"
        override val skip = "跳过"
        override val save = "保存"
        override val cancel = "取消"
        override val delete = "删除"
        override val clear = "清除"
        override val remove = "移除"
        override val pin = "置顶"
        override val unpin = "取消置顶"
        override val copy = "复制"
        override val testConnection = "测试连接并拉取模型"
        override val connectionOk = "连接成功"
        override val connectionFailed = "连接失败"
        override val modelsCountUnit = "个模型"
        override val onboardWelcomeTitle = "欢迎使用 Wusper Code"
        override val onboardWelcomeSubtitle = "专为 Android 平板打造的现代黑白极简 AI Agent Harness"
        override val onboardLangTitle = "选择界面语言"
        override val onboardByokTitle = "配置 API 服务商 (BYOK)"
        override val onboardByokSubtitle = "选择预设服务商并预览端点，或自定义任意兼容 API 链接"
        override val onboardProvider = "选择服务商"
        override val onboardEndpointPreview = "端点链接预览"
        override val onboardApiKey = "API Key / Token"
        override val onboardWorkspaceTitle = "选择工作区位置"
        override val onboardWorkspaceSubtitle = "AI 代理的本地 Linux 环境默认将在此工作区内运作"
        override val onboardPrivateWs = "App 私有目录工作区"
        override val onboardPrivateWsDesc = "存储于应用沙盒内，免额外权限，即时可用且安全隔离"
        override val onboardDeviceWs = "设备存储空间目录"
        override val onboardDeviceWsDesc = "挂载设备上的自定义文件夹，方便与其他 App 或 Git 项目共享"
        override val onboardPickFolder = "选择文件夹"
        override val onboardPermTitle = "默认访问权限与联网"
        override val onboardPermSubtitle = "决定代理执行本地 Linux 命令时的审查策略"
        override val onboardThemeTitle = "视觉风格与个性化"
        override val onboardThemeSubtitle = "挑选黑白平面主题，或为空旷主画面设置背景"
        override val uploadBackgroundImage = "上传主画面背景图片"
        override val catModelApi = "模型与 API"
        override val catAgentHarness = "代理引擎"
        override val catLinuxWorkspace = "Linux 与工作区"
        override val catAppearance = "外观与背景"
        override val catInputInteraction = "输入与交互"
        override val catNotifications = "通知与反馈"
        override val catSecurityPrivacy = "安全与隐私"
        override val catLanguage = "语言与地区"
        override val catDataPrivacy = "数据、备份与存储"
        override val catDeveloper = "开发者与诊断"
        override val catAbout = "关于与开源"
        override val cardApiProvider = "API 服务商与端点设置"
        override val labelBaseUrl = "端点基础链接 (Base URL)"
        override val labelApiKeyByok = "API 密钥 (BYOK)"
        override val labelOrgId = "组织 / 项目 ID（选填）"
        override val cardModelSampling = "模型、推理与采样参数"
        override val labelActiveModel = "当前使用模型 ID"
        override val labelFallbackModel = "备用模型 ID（选填）"
        override val labelTemperature = "温度 (Temperature)"
        override val labelTopP = "核采样 (Top-P)"
        override val labelFreqPenalty = "频率惩罚 (Frequency Penalty)"
        override val labelPresPenalty = "存在惩罚 (Presence Penalty)"
        override val labelMaxOutputTokens = "最大输出 Token 数"
        override val labelRequestTimeout = "API 请求超时（秒）"
        override val labelAutoRetry = "429 / 5xx 自动重试次数"
        override val labelCustomHeaders = "自定义 HTTP 请求头（每行一组 Header: Value）"
        override val cardPermPolicies = "访问权限与命令安全策略"
        override val labelSafeWhitelist = "自动审查安全只读白名单（逗号分隔）"
        override val labelBlockedBlacklist = "强制拦截危险命令黑名单（逗号分隔）"
        override val cardLoopContext = "自主循环、上下文与子代理"
        override val swAutoContinueTitle = "未输出 <done> 时自动续行"
        override val swAutoContinueSub = "只要代理尚未发出 <done> 信号，即允许连续执行后续步骤"
        override val labelMaxSteps = "单次任务最大自动续行步数"
        override val labelSubagentDepth = "子代理最大递归深度"
        override val labelContextWindow = "上下文窗口上限（Tokens）"
        override val labelAutoCompact = "自动上下文压缩阈值"
        override val swInjectTreeTitle = "自动注入工作区文件树"
        override val swInjectTreeSub = "在系统提示中提供当前工作区的目录结构快照"
        override val labelTreeDepth = "文件树扫描深度"
        override val swInjectDiagTitle = "自动注入 Linux 环境诊断"
        override val swInjectDiagSub = "让代理实时掌握系统架构、Shell 与可用命令工具"
        override val labelSubagentModel = "子代理专用模型覆盖（留空则与主模型相同）"
        override val cardMemoryPrompt = "持久记忆与自定义系统提示"
        override val labelUserMemory = "持久用户记忆与编码偏好规则"
        override val labelCustomSystemPrompt = "自定义系统提示词附加段落"
        override val cardWorkspaceStorage = "工作区存储位置"
        override val labelActivePath = "当前工作区路径："
        override val btnClearWorkspaceTemp = "清理工作区临时文件与附件缓存"
        override val toastClearedTemp = "已清理 %d 个临时项目"
        override val cardLinuxShell = "本地 Linux Shell 与联网环境"
        override val swNetworkAccessTitle = "允许代理联网访问"
        override val swNetworkAccessSub = "启用 <fetch>、外部工具连接与联网 Shell 命令"
        override val labelShellBinary = "Shell 可执行文件路径"
        override val labelHttpProxy = "HTTP / SOCKS 代理地址（选填）"
        override val labelCommandTimeout = "单次命令超时（秒）"
        override val labelMaxOutputChars = "命令输出最大字符数"
        override val labelEnvVars = "自定义环境变量（每行 KEY=VALUE）"
        override val btnRefreshDiagnostics = "重新检测 Linux 环境诊断"
        override val cardMonoTheme = "黑白平面主题"
        override val cardMainBg = "主画面自定义背景"
        override val btnUploadBg = "上传背景图片"
        override val labelBgOpacity = "背景图片不透明度"
        override val labelBgScrim = "背景遮罩压暗程度"
        override val labelBgBlur = "背景高斯模糊半径"
        override val cardTabletLayout = "平板布局与排版细节"
        override val labelSidebarWidth = "左侧菜单宽度比例"
        override val labelInputMargin = "底部输入框两侧留白比例"
        override val labelMessageMaxWidth = "对话内容区最大宽度"
        override val labelUiFontScale = "界面字体缩放倍率"
        override val labelCodeFontSize = "代码字体大小"
        override val swCompactDensityTitle = "紧凑对话排布密度"
        override val swCompactDensitySub = "缩小消息间距，适合长时间代码审阅"
        override val swQuickStartersTitle = "留白主画面显示快速示例"
        override val swQuickStartersSub = "在新会话空白画面上显示可点击的快速任务建议"
        override val swModelBadgeTitle = "在回复中显示模型标签"
        override val swModelBadgeSub = "标注该轮代理回复所使用的模型名称"
        override val swTimestampsTitle = "显示消息时间戳"
        override val swTimestampsSub = "在对话气泡旁显示发送与完成时间"
        override val swStreamCursorTitle = "显示流式输出光标"
        override val swStreamCursorSub = "在 <reply> 流式输出时显示动态方块光标"
        override val swAutoExpandThinkTitle = "自动展开 <thinking> 区块"
        override val swAutoExpandThinkSub = "默认隐藏收起，开启后将自动展开思考过程"
        override val swAutoExpandWorkTitle = "自动展开 <working> 区块"
        override val swAutoExpandWorkSub = "默认隐藏收起，开启后将自动展开工作进度"
        override val swAutoExpandRunTitle = "默认展开 <run> 命令输出"
        override val swAutoExpandRunSub = "自动显示本地 Linux 命令的执行结果"
        override val swKeepScreenOnTitle = "代理运行时保持屏幕常亮"
        override val swKeepScreenOnSub = "防止平板在长时间自主执行任务途中自动休眠"
        override val cardInputKeyboard = "输入框与平板实体键盘"
        override val swEnterSendsTitle = "实体键盘按 Enter 直接发送"
        override val swEnterSendsSub = "外接键盘时 Enter 发送、Shift+Enter 换行"
        override val swMidRunInjectTitle = "启用运行中插入／补充指令"
        override val swMidRunInjectSub = "代理执行期间输入文字时，停止键将动态转为发送以中途插入"
        override val swAutoScrollTitle = "流式输出时自动滚动到底部"
        override val swAutoScrollSub = "实时跟随最新输出的代理内容"
        override val swHapticTitle = "触觉震动反馈"
        override val swHapticSub = "点击菜单与批准命令时提供细微震动提示"
        override val labelAskMaxHeight = "HTML <ask> 交互卡片最大高度"
        override val cardNotifications = "代理通知与提醒"
        override val swNotifyCompleteTitle = "任务完成时提醒"
        override val swNotifyCompleteSub = "当长任务输出 <done> 结束时发出提示"
        override val swNotifyApprovalTitle = "需要审查或交互时提醒"
        override val swNotifyApprovalSub = "当代理暂停等待批准 <run> 或回复 <ask> 时提醒"
        override val swCompletionVibTitle = "完成时短震动提示"
        override val swCompletionVibSub = "任务结束时给予轻微震动反馈"
        override val cardSecurity = "隐私保护与密钥遮蔽"
        override val swRedactSecretsTitle = "自动遮蔽命令输出中的密钥"
        override val swRedactSecretsSub = "在将 stdout 回传给模型前，自动遮蔽 API Key、PAT 与 Bearer Token"
        override val swSecureScreenTitle = "防止截屏与多任务预览泄露"
        override val swSecureScreenSub = "启用 Android FLAG_SECURE 保护整个应用程序画面"
        override val swEphemeralTitle = "默认使用无痕会话模式"
        override val swEphemeralSub = "对话仅保留于内存中，不写入 App 私有磁盘"
        override val cardInterfaceLang = "应用程序界面语言"
        override val cardAgentLang = "代理默认回复语言与时间格式"
        override val langAutoMatch = "自动（跟随用户输入语言）"
        override val sw24hClockTitle = "使用 24 小时制时间格式"
        override val sw24hClockSub = "在对话记录与消息中采用 24 小时制显示"
        override val cardPrivateStorage = "App 私有对话记录存储"
        override val labelSavedSessionsFmt = "已保存会话：%d 条（占用私有空间 %.1f KB）"
        override val btnCopySessionsJson = "复制全部会话 JSON"
        override val toastSessionsCopied = "已复制全部会话 JSON"
        override val btnClearAllHistory = "清除全部对话记录"
        override val dialogClearHistoryTitle = "确定要清除全部对话记录？"
        override val dialogClearHistoryBody = "这将永久删除存储于 App 私有目录中的所有历史会话且无法恢复。"
        override val cardBackupRestore = "配置文件备份与还原"
        override val btnExportConfigNoKeys = "导出配置 JSON（不含密钥）"
        override val toastConfigCopied = "已复制脱敏配置 JSON"
        override val btnImportConfigJson = "导入配置 JSON"
        override val dialogImportTitle = "导入 Wusper Code 配置 JSON"
        override val dialogImportHint = "粘贴先前导出的配置 JSON 内容..."
        override val toastConfigImported = "配置已成功导入"
        override val toastInvalidJson = "JSON 格式无效，请检查后重试"
        override val cardOnboardingReset = "引导与重置"
        override val btnRerunOnboarding = "重新进入初次使用引导"
        override val btnResetAllSettings = "重置所有设置为默认值"
        override val cardDevDiag = "代理引擎调试与诊断"
        override val swRawXmlTitle = "显示原始 XML 标签调试视图"
        override val swRawXmlSub = "查看原始协议标签边界以便调试自定义提示词"
        override val swTokenEstTitle = "显示上下文 Token 估算"
        override val swTokenEstSub = "在界面上显示约略的上下文 Token 消耗量"
        override val swVerboseSseTitle = "详细 SSE 流式日志"
        override val swVerboseSseSub = "将原始流式数据包记录至 Android Logcat 供开发查看"
        override val btnInspectPrompt = "预览当前实时系统提示词"
        override val dialogPromptTitle = "实时代理系统提示词预览"
        override val toastPromptCopied = "已复制系统提示词"
        override val labelVersionMeta = "版本 %s（Build %d）· MIT 开源协议"
        override val labelReleaseSigning = "发行签名：固定 PKCS12 Keystore（wusper-code-release）"
        override val labelSupportedTags = "支持的代理流式标签协议："
        override val supportedTagsDesc = "<thinking>、<working>、<reply>、<run>、<subagent>、<ask>（HTML WebView）、<read>、<write>、<edit>、<fetch>、<tool>、<done>（结束信号，内容自动销毁）"
        override val toolsSubtitle = "管理代理的本地能力与外部服务连接（如 Google Drive、GitHub、MCP）"
        override val builtinCapabilities = "内置核心能力"
        override val externalIntegrations = "外部工具连接"
        override val addCustomTool = "新增自定义 HTTP / MCP 工具"
        override val connectedBadge = "已连接"
        override val configure = "配置"
        override val dialogCustomToolTitle = "自定义 HTTP / MCP 工具"
        override val labelToolName = "工具名称"
        override val labelToolDesc = "提供给代理的功能说明"
        override val labelToolEndpoint = "端点链接 (Endpoint URL)"
        override val labelDriveToken = "Google Drive OAuth Access Token"
        override val labelGithubPat = "GitHub 个人访问令牌 (PAT)"
        override val labelGenericApiKey = "API Key / Bearer Token"
        override val labelDriveFolderId = "默认文件夹 ID（选填）"
        override val labelGithubRepo = "默认 owner/repo（选填）"
        override val labelAuthHeader = "认证请求头名称（如 Authorization）"
        override val labelHttpMethod = "HTTP 方法（GET / POST）"
        override val emptyHeroTitle = "Wusper Code"
        override val emptyHeroSubtitle = "本地 Linux 执行 · 多标签流式代理 · 子代理协作"
        override val quickPrompt1 = "检查当前工作区结构与系统环境"
        override val quickPrompt2 = "创建一个 Python 脚本并执行测试"
        override val quickPrompt3 = "启动子代理分析项目并以交互表单询问我"
        override val expandWorkProcess = "展开工作过程"
        override val collapseWorkProcess = "收起工作过程"
        override val processItemsUnit = "项"
    }

        private val en: AppStrings = object : AppStrings {
        override val appName = "Wusper Code"
        override val tagline = "Tablet-First Monochrome AI Agent Harness"
        override val newSession = "New Session"
        override val toolsManager = "Tools Manager"
        override val settings = "Settings"
        override val conversationHistory = "History"
        override val noConversations = "No conversations yet"
        override val searchHistory = "Search sessions..."
        override val inputPlaceholder = "Give Wusper Agent a task to build, run, or research..."
        override val injectPlaceholder = "Agent running — type to inject or steer mid-run..."
        override val send = "Send"
        override val inject = "Inject"
        override val injectedBadge = "Injected"
        override val stop = "Stop"
        override val attachMedia = "Attach Media"
        override val attachFile = "Attach File"
        override val addSource = "Add Source"
        override val addSourceUrl = "Web URL Source"
        override val addSourceWorkspace = "Workspace File"
        override val addSourceClipboard = "Clipboard Text"
        override val accessPermission = "Access Permission"
        override val permAlwaysReview = "Always Review"
        override val permAutoReview = "Auto Review"
        override val permWorkspaceFull = "Workspace Full"
        override val permFullAccess = "Full Access"
        override val permAlwaysReviewDesc = "Manually approve every Linux command and write action"
        override val permAutoReviewDesc = "Spawns a temporary independent AI reviewer to audit each command before running"
        override val permWorkspaceFullDesc = "Full autonomy inside workspace; blocks paths outside workspace"
        override val permFullAccessDesc = "Unrestricted device filesystem and Linux shell access"
        override val modelAndEffort = "Model & Effort"
        override val thinkingEffort = "Thinking Effort"
        override val refreshModels = "Fetch Models"
        override val fetchingModels = "Fetching provider model list..."
        override val searchModels = "Filter models..."
        override val noModelsFound = "No models loaded yet. Check API key or type model ID."
        override val thinking = "Thinking"
        override val working = "Working"
        override val commandRun = "Linux Command"
        override val subagent = "Subagent"
        override val askPrompt = "Agent Question"
        override val askFallbackPlaceholder = "Or type a direct answer..."
        override val actionRead = "Read File"
        override val actionWrite = "Write File"
        override val actionEdit = "Edit File"
        override val actionFetch = "Web Fetch"
        override val actionTool = "Tool"
        override val actionGeneric = "Action"
        override val approve = "Approve"
        override val reject = "Reject"
        override val running = "Running"
        override val completed = "Completed"
        override val rejected = "Rejected"
        override val failed = "Failed"
        override val awaitingApproval = "Review Required"
        override val back = "Back"
        override val next = "Next"
        override val finish = "Get Started"
        override val skip = "Skip"
        override val save = "Save"
        override val cancel = "Cancel"
        override val delete = "Delete"
        override val clear = "Clear"
        override val remove = "Remove"
        override val pin = "Pin"
        override val unpin = "Unpin"
        override val copy = "Copy"
        override val testConnection = "Test & Fetch Models"
        override val connectionOk = "Connected"
        override val connectionFailed = "Connection failed"
        override val modelsCountUnit = "models"
        override val onboardWelcomeTitle = "Welcome to Wusper Code"
        override val onboardWelcomeSubtitle = "A monochrome tablet-first AI Agent Harness built for real execution"
        override val onboardLangTitle = "Choose Language"
        override val onboardByokTitle = "Configure API Provider (BYOK)"
        override val onboardByokSubtitle = "Pick a preset with endpoint preview or enter any custom OpenAI/Anthropic URL"
        override val onboardProvider = "Provider"
        override val onboardEndpointPreview = "Endpoint Preview"
        override val onboardApiKey = "API Key / Token"
        override val onboardWorkspaceTitle = "Select Workspace"
        override val onboardWorkspaceSubtitle = "Where the agent's local Linux environment operates by default"
        override val onboardPrivateWs = "App Private Workspace"
        override val onboardPrivateWsDesc = "Sandboxed inside app storage. Zero extra permissions, ready immediately."
        override val onboardDeviceWs = "Device Storage Folder"
        override val onboardDeviceWsDesc = "Mount a folder from device storage to share projects with other apps."
        override val onboardPickFolder = "Pick Folder"
        override val onboardPermTitle = "Default Permissions & Network"
        override val onboardPermSubtitle = "Control how local Linux commands are reviewed before execution"
        override val onboardThemeTitle = "Theme & Canvas"
        override val onboardThemeSubtitle = "Choose your monochrome finish and optional canvas background"
        override val uploadBackgroundImage = "Upload Background Image"
        override val catModelApi = "Model & API"
        override val catAgentHarness = "Agent Harness"
        override val catLinuxWorkspace = "Linux & Workspace"
        override val catAppearance = "Appearance & Background"
        override val catInputInteraction = "Input & Interaction"
        override val catNotifications = "Notifications"
        override val catSecurityPrivacy = "Security & Privacy"
        override val catLanguage = "Language & Region"
        override val catDataPrivacy = "Backup & Storage"
        override val catDeveloper = "Developer & Debug"
        override val catAbout = "About & Open Source"
        override val cardApiProvider = "API Provider & Endpoint"
        override val labelBaseUrl = "Base URL"
        override val labelApiKeyByok = "API Key (BYOK)"
        override val labelOrgId = "Organization / Project ID (Optional)"
        override val cardModelSampling = "Model, Reasoning & Sampling"
        override val labelActiveModel = "Active Model ID"
        override val labelFallbackModel = "Fallback Model ID (Optional)"
        override val labelTemperature = "Temperature"
        override val labelTopP = "Top-P"
        override val labelFreqPenalty = "Frequency Penalty"
        override val labelPresPenalty = "Presence Penalty"
        override val labelMaxOutputTokens = "Max Output Tokens"
        override val labelRequestTimeout = "Request Timeout (s)"
        override val labelAutoRetry = "Auto-Retry on 429 / 5xx"
        override val labelCustomHeaders = "Custom HTTP Headers (Header: Value per line)"
        override val cardPermPolicies = "Permissions & Command Policies"
        override val labelSafeWhitelist = "Auto-Review Safe Commands Whitelist (CSV)"
        override val labelBlockedBlacklist = "Hard-Blocked Dangerous Commands Blacklist (CSV)"
        override val cardLoopContext = "Autonomous Loop, Context & Subagents"
        override val swAutoContinueTitle = "Auto-Continue Until <done>"
        override val swAutoContinueSub = "Allow agent to continue multi-step execution whenever <done> is absent"
        override val labelMaxSteps = "Max Auto-Continue Steps"
        override val labelSubagentDepth = "Subagent Max Recursion Depth"
        override val labelContextWindow = "Context Window Budget (tokens)"
        override val labelAutoCompact = "Auto-Compact Threshold"
        override val swInjectTreeTitle = "Inject Workspace File Tree"
        override val swInjectTreeSub = "Include directory tree snapshot in system context"
        override val labelTreeDepth = "Workspace Tree Scan Depth"
        override val swInjectDiagTitle = "Inject Linux Diagnostics"
        override val swInjectDiagSub = "Provide OS, shell, and available CLI tools to agent"
        override val labelSubagentModel = "Subagent Model Override (blank = same as main)"
        override val cardMemoryPrompt = "Memory & Custom System Prompt"
        override val labelUserMemory = "Persistent User Memory / Coding Rules"
        override val labelCustomSystemPrompt = "Custom System Prompt Appendix"
        override val cardWorkspaceStorage = "Workspace Storage"
        override val labelActivePath = "Active Path: "
        override val btnClearWorkspaceTemp = "Clear Workspace Temp & Attachments"
        override val toastClearedTemp = "Cleared %d temp items"
        override val cardLinuxShell = "Local Linux Shell & Network"
        override val swNetworkAccessTitle = "Agent Network Access"
        override val swNetworkAccessSub = "Enable <fetch>, external tools, and networked shell commands"
        override val labelShellBinary = "Shell Binary Path"
        override val labelHttpProxy = "HTTP / SOCKS Proxy URL (Optional)"
        override val labelCommandTimeout = "Command Timeout (s)"
        override val labelMaxOutputChars = "Max Output Chars"
        override val labelEnvVars = "Environment Variables (KEY=VALUE per line)"
        override val btnRefreshDiagnostics = "Refresh Environment Diagnostics"
        override val cardMonoTheme = "Monochrome Theme"
        override val cardMainBg = "Main Screen Background"
        override val btnUploadBg = "Upload Background"
        override val labelBgOpacity = "Background Opacity"
        override val labelBgScrim = "Background Scrim Dimming"
        override val labelBgBlur = "Background Blur Radius"
        override val cardTabletLayout = "Tablet Layout & Typography"
        override val labelSidebarWidth = "Sidebar Width Ratio"
        override val labelInputMargin = "Input Bar Side Margin"
        override val labelMessageMaxWidth = "Message Stream Max Width"
        override val labelUiFontScale = "UI Font Scale"
        override val labelCodeFontSize = "Code Font Size"
        override val swCompactDensityTitle = "Compact Message Density"
        override val swCompactDensitySub = "Tighter vertical rhythm for long coding sessions"
        override val swQuickStartersTitle = "Show Quick Starter Prompts"
        override val swQuickStartersSub = "Display starter chips on empty main canvas"
        override val swModelBadgeTitle = "Show Model Badge on Replies"
        override val swModelBadgeSub = "Display which model generated each assistant turn"
        override val swTimestampsTitle = "Show Timestamps on Messages"
        override val swTimestampsSub = "Show send/completion time beside bubbles"
        override val swStreamCursorTitle = "Show Streaming Cursor"
        override val swStreamCursorSub = "Display live cursor indicator while streaming <reply>"
        override val swAutoExpandThinkTitle = "Auto-Expand <thinking>"
        override val swAutoExpandThinkSub = "Expand reasoning blocks automatically (default hidden)"
        override val swAutoExpandWorkTitle = "Auto-Expand <working>"
        override val swAutoExpandWorkSub = "Expand working progress blocks automatically (default hidden)"
        override val swAutoExpandRunTitle = "Auto-Expand <run> Output"
        override val swAutoExpandRunSub = "Keep command terminal output expanded by default"
        override val swKeepScreenOnTitle = "Keep Screen On While Running"
        override val swKeepScreenOnSub = "Prevent tablet sleep during long autonomous runs"
        override val cardInputKeyboard = "Composer & Hardware Keyboard"
        override val swEnterSendsTitle = "Enter Sends on Hardware Keyboard"
        override val swEnterSendsSub = "Press Enter to send (Shift+Enter for newline) on tablet keyboards"
        override val swMidRunInjectTitle = "Enable Mid-Run Injection / Steering"
        override val swMidRunInjectSub = "Typing while agent runs turns Stop into Send to inject instructions"
        override val swAutoScrollTitle = "Auto-Scroll While Streaming"
        override val swAutoScrollSub = "Keep conversation pinned to the latest streaming tokens"
        override val swHapticTitle = "Haptic Feedback"
        override val swHapticSub = "Subtle tactile feedback on actions and approvals"
        override val labelAskMaxHeight = "HTML <ask> Card Max Height"
        override val cardNotifications = "Agent Alerts & Feedback"
        override val swNotifyCompleteTitle = "Notify on Task Completion"
        override val swNotifyCompleteSub = "Alert when a multi-step agent run emits <done>"
        override val swNotifyApprovalTitle = "Notify on Approval or <ask>"
        override val swNotifyApprovalSub = "Alert when the agent pauses waiting for your review or HTML reply"
        override val swCompletionVibTitle = "Subtle Completion Vibration"
        override val swCompletionVibSub = "Short pulse when background execution finishes"
        override val cardSecurity = "App Privacy & Secret Protection"
        override val swRedactSecretsTitle = "Redact Secrets from Command Output"
        override val swRedactSecretsSub = "Mask API keys, GitHub PATs, and Bearer tokens before feeding stdout back to LLM"
        override val swSecureScreenTitle = "Block Screenshots & Recents Preview"
        override val swSecureScreenSub = "Enforce Android FLAG_SECURE across the app window"
        override val swEphemeralTitle = "Ephemeral / Incognito Sessions by Default"
        override val swEphemeralSub = "Keep conversations in memory only without writing to private disk"
        override val cardInterfaceLang = "Interface Language"
        override val cardAgentLang = "Agent Language & Time Format"
        override val langAutoMatch = "Auto (Match User)"
        override val sw24hClockTitle = "Use 24-Hour Clock"
        override val sw24hClockSub = "Format session timestamps in 24-hour notation"
        override val cardPrivateStorage = "Private App Storage & Sessions"
        override val labelSavedSessionsFmt = "Saved Sessions: %d (%.1f KB in private storage)"
        override val btnCopySessionsJson = "Copy Sessions JSON"
        override val toastSessionsCopied = "Sessions JSON copied"
        override val btnClearAllHistory = "Clear All History"
        override val dialogClearHistoryTitle = "Clear all conversation history?"
        override val dialogClearHistoryBody = "This permanently deletes all saved sessions in private app storage."
        override val cardBackupRestore = "Configuration Backup & Restore"
        override val btnExportConfigNoKeys = "Export Config (No Keys)"
        override val toastConfigCopied = "Sanitized config copied"
        override val btnImportConfigJson = "Import Config JSON"
        override val dialogImportTitle = "Import Configuration JSON"
        override val dialogImportHint = "Paste exported Wusper Code settings JSON..."
        override val toastConfigImported = "Configuration imported"
        override val toastInvalidJson = "Invalid JSON format"
        override val cardOnboardingReset = "Onboarding & Factory Reset"
        override val btnRerunOnboarding = "Re-run Onboarding Wizard"
        override val btnResetAllSettings = "Reset All Settings"
        override val cardDevDiag = "Harness Diagnostics & Debugging"
        override val swRawXmlTitle = "Show Raw XML Tag Debug View"
        override val swRawXmlSub = "Display raw protocol tag boundaries for debugging custom prompts"
        override val swTokenEstTitle = "Show Token / Character Estimate"
        override val swTokenEstSub = "Display approximate context size badge"
        override val swVerboseSseTitle = "Verbose SSE Stream Logging"
        override val swVerboseSseSub = "Log raw streaming chunks to Android Logcat"
        override val btnInspectPrompt = "Inspect Live System Prompt"
        override val dialogPromptTitle = "Live Agent System Prompt"
        override val toastPromptCopied = "Prompt copied"
        override val labelVersionMeta = "Version %s (Build %d) · MIT Open Source"
        override val labelReleaseSigning = "Release Signing: Fixed PKCS12 Keystore (wusper-code-release)"
        override val labelSupportedTags = "Supported Agent Streaming Tags:"
        override val supportedTagsDesc = "<thinking>, <working>, <reply>, <run>, <subagent>, <ask> (HTML WebView), <read>, <write>, <edit>, <fetch>, <tool>, <done> (discarded termination signal)"
        override val toolsSubtitle = "Manage local agent capabilities and external integrations (Google Drive, GitHub, MCP)"
        override val builtinCapabilities = "Built-in Capabilities"
        override val externalIntegrations = "External Integrations"
        override val addCustomTool = "Add Custom HTTP / MCP Tool"
        override val connectedBadge = "Connected"
        override val configure = "Configure"
        override val dialogCustomToolTitle = "Custom Tool / MCP"
        override val labelToolName = "Tool Name"
        override val labelToolDesc = "Description for Agent"
        override val labelToolEndpoint = "Endpoint URL"
        override val labelDriveToken = "Google Drive OAuth Access Token"
        override val labelGithubPat = "GitHub Personal Access Token (PAT)"
        override val labelGenericApiKey = "API Key / Bearer Token"
        override val labelDriveFolderId = "Default Folder ID (Optional)"
        override val labelGithubRepo = "Default owner/repo (Optional)"
        override val labelAuthHeader = "Auth Header Name (e.g. Authorization)"
        override val labelHttpMethod = "HTTP Method (GET / POST)"
        override val emptyHeroTitle = "Wusper Code"
        override val emptyHeroSubtitle = "Local Linux Execution · Streaming Tag Agent · Subagents"
        override val quickPrompt1 = "Inspect current workspace structure and Linux environment"
        override val quickPrompt2 = "Create a script in workspace and run verification tests"
        override val quickPrompt3 = "Spawn a subagent to analyze a topic and ask me via HTML form"
        override val expandWorkProcess = "Expand work process"
        override val collapseWorkProcess = "Collapse work process"
        override val processItemsUnit = "items"
    }
}
