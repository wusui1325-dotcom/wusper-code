package com.wusper.code.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wusper.code.BuildConfig
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.*
import androidx.compose.ui.platform.LocalContext
import com.wusper.code.ui.components.FailurePoliciesEditor
import com.wusper.code.ui.components.WusperLogoImage
import com.wusper.code.ui.components.openAllFilesAccessSettings
import com.wusper.code.ui.components.permissionIcon
import com.wusper.code.ui.onboarding.MonoFilledButton
import com.wusper.code.ui.onboarding.monoTextFieldColors
import com.wusper.code.ui.viewmodel.AppScreen
import com.wusper.code.ui.viewmodel.MainUiState
import com.wusper.code.ui.viewmodel.MainViewModel
import kotlin.math.roundToInt

private enum class SettingsCategory(val icon: ImageVector) {
    MODEL_API(Icons.Rounded.AutoAwesome),
    AGENT_HARNESS(Icons.Rounded.Hub),
    LINUX_WORKSPACE(Icons.Rounded.Terminal),
    GITHUB(Icons.Rounded.Code),
    APPEARANCE(Icons.Rounded.Palette),
    INPUT_INTERACTION(Icons.Rounded.Keyboard),
    NOTIFICATIONS(Icons.Rounded.Notifications),
    SECURITY_PRIVACY(Icons.Rounded.Lock),
    LANGUAGE(Icons.Rounded.Translate),
    BACKUP_STORAGE(Icons.Rounded.Storage),
    DEVELOPER(Icons.Rounded.BugReport),
    ABOUT(Icons.Rounded.Info)
}

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    state: MainUiState
) {
    val settings = state.settings
    val strings = Localization.of(settings.language)
    val clipboard = LocalClipboardManager.current
    var activeCategory by remember { mutableStateOf(SettingsCategory.MODEL_API) }
    var showApiKey by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonText by remember { mutableStateOf("") }
    var showPromptPreview by remember { mutableStateOf(false) }
    var feedbackToast by remember { mutableStateOf<String?>(null) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri -> if (uri != null) vm.onWorkspaceFolderPicked(uri) }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri -> if (uri != null) vm.onBackgroundImagePicked(uri) }

    fun categoryTitle(cat: SettingsCategory): String = when (cat) {
        SettingsCategory.MODEL_API -> strings.catModelApi
        SettingsCategory.AGENT_HARNESS -> strings.catAgentHarness
        SettingsCategory.LINUX_WORKSPACE -> strings.catLinuxWorkspace
        SettingsCategory.GITHUB -> "GitHub"
        SettingsCategory.APPEARANCE -> strings.catAppearance
        SettingsCategory.INPUT_INTERACTION -> strings.catInputInteraction
        SettingsCategory.NOTIFICATIONS -> strings.catNotifications
        SettingsCategory.SECURITY_PRIVACY -> strings.catSecurityPrivacy
        SettingsCategory.LANGUAGE -> strings.catLanguage
        SettingsCategory.BACKUP_STORAGE -> strings.catDataPrivacy
        SettingsCategory.DEVELOPER -> strings.catDeveloper
        SettingsCategory.ABOUT -> strings.catAbout
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { vm.navigateTo(AppScreen.WORKSPACE) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = strings.back, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(strings.settings, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (feedbackToast != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { feedbackToast = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        feedbackToast.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isTabletWide = maxWidth >= 680.dp

            if (isTabletWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(248.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp)
                    ) {
                        SettingsCategory.entries.forEach { cat ->
                            val selected = cat == activeCategory
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { activeCategory = cat }
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = categoryTitle(cat),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 36.dp)
                    ) {
                        SettingsCategoryContent(
                            category = activeCategory,
                            vm = vm,
                            state = state,
                            showApiKey = showApiKey,
                            onToggleShowKey = { showApiKey = !showApiKey },
                            onPickFolder = { folderPicker.launch(null) },
                            onPickBg = { bgPicker.launch("image/*") },
                            onRequestClearHistory = { confirmClearHistory = true },
                            onCopyText = { label, text ->
                                clipboard.setText(AnnotatedString(text))
                                feedbackToast = label
                            },
                            onOpenImportDialog = { showImportDialog = true },
                            onOpenPromptPreview = { showPromptPreview = true },
                            onNotify = { feedbackToast = it }
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        SettingsCategory.entries.forEach { cat ->
                            val selected = cat == activeCategory
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                                    .clickable { activeCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = categoryTitle(cat),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        SettingsCategoryContent(
                            category = activeCategory,
                            vm = vm,
                            state = state,
                            showApiKey = showApiKey,
                            onToggleShowKey = { showApiKey = !showApiKey },
                            onPickFolder = { folderPicker.launch(null) },
                            onPickBg = { bgPicker.launch("image/*") },
                            onRequestClearHistory = { confirmClearHistory = true },
                            onCopyText = { label, text ->
                                clipboard.setText(AnnotatedString(text))
                                feedbackToast = label
                            },
                            onOpenImportDialog = { showImportDialog = true },
                            onOpenPromptPreview = { showPromptPreview = true },
                            onNotify = { feedbackToast = it }
                        )
                    }
                }
            }
        }
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null) },
            title = { Text(strings.dialogClearHistoryTitle) },
            text = { Text(strings.dialogClearHistoryBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.clearAllSessions()
                        confirmClearHistory = false
                    }
                ) { Text(strings.delete, color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            icon = { Icon(Icons.Rounded.FileUpload, contentDescription = null) },
            title = { Text(strings.dialogImportTitle) },
            text = {
                TextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    placeholder = { Text(strings.dialogImportHint) },
                    minLines = 5,
                    maxLines = 10,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ok = vm.importConfigJson(importJsonText)
                        feedbackToast = if (ok) strings.toastConfigImported else strings.toastInvalidJson
                        if (ok) {
                            importJsonText = ""
                            showImportDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showPromptPreview) {
        val promptText = remember { vm.previewCurrentSystemPrompt() }
        AlertDialog(
            onDismissRequest = { showPromptPreview = false },
            icon = { Icon(Icons.Rounded.Preview, contentDescription = null) },
            title = { Text(strings.dialogPromptTitle) },
            text = {
                Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        text = promptText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(promptText))
                    feedbackToast = strings.toastPromptCopied
                    showPromptPreview = false
                }) { Text(strings.copy) }
            },
            dismissButton = {
                TextButton(onClick = { showPromptPreview = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsCategoryContent(
    category: SettingsCategory,
    vm: MainViewModel,
    state: MainUiState,
    showApiKey: Boolean,
    onToggleShowKey: () -> Unit,
    onPickFolder: () -> Unit,
    onPickBg: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenImportDialog: () -> Unit,
    onOpenPromptPreview: () -> Unit,
    onNotify: (String) -> Unit
) {
    val s = state.settings
    val strings = Localization.of(s.language)
    val context = LocalContext.current

    when (category) {
        SettingsCategory.MODEL_API -> {
            SettingsCard(title = strings.cardApiProvider, icon = Icons.Rounded.CloudQueue) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ProviderPresets.all.forEach { preset ->
                        val active = s.providerId == preset.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable {
                                    vm.updateSettings {
                                        it.copy(
                                            providerId = preset.id,
                                            apiBaseUrl = if (preset.id == "custom") it.apiBaseUrl else preset.baseUrl,
                                            apiProtocol = preset.protocol,
                                            selectedModel = preset.defaultModel.ifBlank { it.selectedModel }
                                        )
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                Localization.providerDisplayName(s.language, preset),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = s.apiBaseUrl,
                    onValueChange = { v -> vm.updateSettings { it.copy(apiBaseUrl = v) } },
                    label = { Text(strings.labelBaseUrl) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.apiKey,
                    onValueChange = { v -> vm.updateSettings { it.copy(apiKey = v) } },
                    label = { Text(strings.labelApiKeyByok) },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = onToggleShowKey) {
                            Icon(if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null)
                        }
                    },
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.organizationId,
                    onValueChange = { v -> vm.updateSettings { it.copy(organizationId = v) } },
                    label = { Text(strings.labelOrgId) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ApiProtocol.entries.forEach { proto ->
                        val active = s.apiProtocol == proto
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { vm.updateSettings { it.copy(apiProtocol = proto) } }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                Localization.protocolLabel(s.language, proto),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    MonoFilledButton(
                        icon = Icons.Rounded.Refresh,
                        label = strings.refreshModels,
                        onClick = { vm.fetchModelsFromProvider() }
                    )
                }
            }

            SettingsCard(title = strings.cardModelSampling, icon = Icons.Rounded.Tune) {
                TextField(
                    value = s.selectedModel,
                    onValueChange = { v -> vm.updateSettings { it.copy(selectedModel = v) } },
                    label = { Text(strings.labelActiveModel) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.fallbackModel,
                    onValueChange = { v -> vm.updateSettings { it.copy(fallbackModel = v) } },
                    label = { Text(strings.labelFallbackModel) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(strings.thinkingEffort, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ThinkingEffort.entries.forEach { eff ->
                        val active = eff == s.thinkingEffort
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { vm.updateSettings { it.copy(thinkingEffort = eff) } }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                Localization.effortLabel(s.language, eff),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                SliderRow(strings.labelTemperature, s.temperature, 0f..1.5f, "${"%.2f".format(s.temperature)}") { v ->
                    vm.updateSettings { it.copy(temperature = v) }
                }
                SliderRow(strings.labelTopP, s.topP, 0.1f..1f, "${"%.2f".format(s.topP)}") { v ->
                    vm.updateSettings { it.copy(topP = v) }
                }
                SliderRow(strings.labelFreqPenalty, s.frequencyPenalty, -2f..2f, "${"%.2f".format(s.frequencyPenalty)}") { v ->
                    vm.updateSettings { it.copy(frequencyPenalty = v) }
                }
                SliderRow(strings.labelPresPenalty, s.presencePenalty, -2f..2f, "${"%.2f".format(s.presencePenalty)}") { v ->
                    vm.updateSettings { it.copy(presencePenalty = v) }
                }
                SliderRow(strings.labelMaxOutputTokens, s.maxOutputTokens.toFloat(), 1024f..32768f, "${s.maxOutputTokens}") { v ->
                    vm.updateSettings { it.copy(maxOutputTokens = v.roundToInt()) }
                }
                SliderRow(strings.labelRequestTimeout, s.requestTimeoutSeconds.toFloat(), 30f..900f, "${s.requestTimeoutSeconds}s") { v ->
                    vm.updateSettings { it.copy(requestTimeoutSeconds = v.roundToInt()) }
                }
                SliderRow(strings.labelAutoRetry, s.maxApiRetries.toFloat(), 0f..5f, "${s.maxApiRetries}") { v ->
                    vm.updateSettings { it.copy(maxApiRetries = v.roundToInt()) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customHeadersRaw,
                    onValueChange = { v -> vm.updateSettings { it.copy(customHeadersRaw = v) } },
                    label = { Text(strings.labelCustomHeaders) },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SettingsCategory.AGENT_HARNESS -> {
            SettingsCard(title = strings.cardPermPolicies, icon = Icons.Rounded.Shield) {
                PermissionLevel.entries.forEach { level ->
                    val active = s.permissionLevel == level
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { vm.updateSettings { it.copy(permissionLevel = level) } }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            permissionIcon(level),
                            null,
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                Localization.permissionName(s.language, level),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                Localization.permissionDesc(s.language, level),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                TextField(
                    value = s.safeCommandsWhitelist,
                    onValueChange = { v -> vm.updateSettings { it.copy(safeCommandsWhitelist = v) } },
                    label = { Text(strings.labelSafeWhitelist) },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.blockedCommandsBlacklist,
                    onValueChange = { v -> vm.updateSettings { it.copy(blockedCommandsBlacklist = v) } },
                    label = { Text(strings.labelBlockedBlacklist) },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(title = strings.cardLoopContext, icon = Icons.Rounded.Hub) {
                SwitchRow(
                    title = when (s.language) {
                        AppLanguage.ZH_TW -> "Token 節省與加速模式（推薦）"
                        AppLanguage.ZH_CN -> "Token 节省与加速模式（推荐）"
                        AppLanguage.EN -> "Token Saver & Efficiency Mode"
                    },
                    subtitle = when (s.language) {
                        AppLanguage.ZH_TW -> "自動略過歷史思考塊、壓縮舊工具輸出並鼓勵單輪批次呼叫，大幅減少 Token 與等待時間"
                        AppLanguage.ZH_CN -> "自动跳过历史思考块、压缩旧工具输出并鼓励单轮批量调用，大幅减少 Token 与等待时间"
                        AppLanguage.EN -> "Strip old thinking/working traces, compact stale tool outputs, and encourage batched tool calls"
                    },
                    checked = s.tokenSaverMode
                ) { v -> vm.updateSettings { it.copy(tokenSaverMode = v) } }
                SwitchRow(strings.swAutoContinueTitle, strings.swAutoContinueSub, s.autoContinueWithoutDone) { v ->
                    vm.updateSettings { it.copy(autoContinueWithoutDone = v) }
                }
                SliderRow(strings.labelMaxSteps, s.maxAgentSteps.toFloat(), 10f..500f, "${s.maxAgentSteps}") { v ->
                    vm.updateSettings { it.copy(maxAgentSteps = v.roundToInt()) }
                }
                SliderRow(strings.labelSubagentDepth, s.subagentMaxDepth.toFloat(), 1f..5f, "${s.subagentMaxDepth}") { v ->
                    vm.updateSettings { it.copy(subagentMaxDepth = v.roundToInt()) }
                }
                SliderRow(strings.labelContextWindow, s.contextWindowTokens.toFloat(), 16000f..512000f, "${s.contextWindowTokens}") { v ->
                    vm.updateSettings { it.copy(contextWindowTokens = v.roundToInt()) }
                }
                SliderRow(strings.labelAutoCompact, s.autoCompactThresholdPercent.toFloat(), 50f..95f, "${s.autoCompactThresholdPercent}%") { v ->
                    vm.updateSettings { it.copy(autoCompactThresholdPercent = v.roundToInt()) }
                }
                SwitchRow(strings.swInjectTreeTitle, strings.swInjectTreeSub, s.includeWorkspaceTreeInContext) { v ->
                    vm.updateSettings { it.copy(includeWorkspaceTreeInContext = v) }
                }
                SliderRow(strings.labelTreeDepth, s.workspaceTreeMaxDepth.toFloat(), 1f..5f, "${s.workspaceTreeMaxDepth}") { v ->
                    vm.updateSettings { it.copy(workspaceTreeMaxDepth = v.roundToInt()) }
                }
                SwitchRow(strings.swInjectDiagTitle, strings.swInjectDiagSub, s.includeLinuxDiagnosticsInContext) { v ->
                    vm.updateSettings { it.copy(includeLinuxDiagnosticsInContext = v) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.subagentModelOverride,
                    onValueChange = { v -> vm.updateSettings { it.copy(subagentModelOverride = v) } },
                    label = { Text(strings.labelSubagentModel) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(
                title = when (s.language) {
                    AppLanguage.ZH_TW -> "遇到此類問題時的處理策略"
                    AppLanguage.ZH_CN -> "遇到此类问题时的处理策略"
                    AppLanguage.EN -> "Exception & Failure Handling Policies"
                },
                icon = Icons.Rounded.Rule
            ) {
                FailurePoliciesEditor(
                    settings = s,
                    onUpdate = { vm.updateSettings(it) }
                )
            }

            SettingsCard(
                title = when (s.language) {
                    AppLanguage.ZH_TW -> "輸出規範與獨立 AI 自動審查"
                    AppLanguage.ZH_CN -> "输出规范与独立 AI 自动审查"
                    AppLanguage.EN -> "Output Policy & Independent AI Reviewer"
                },
                icon = Icons.Rounded.VerifiedUser
            ) {
                SwitchRow(
                    title = when (s.language) {
                        AppLanguage.ZH_TW -> "程式碼存成工作區檔案，不直接貼進回覆"
                        AppLanguage.ZH_CN -> "代码存成工作区文件，不直接贴进回复"
                        AppLanguage.EN -> "Save Code to Workspace Files Instead of <reply>"
                    },
                    subtitle = when (s.language) {
                        AppLanguage.ZH_TW -> "要求代理將程式碼寫入工作區檔案，僅在 <reply> 報告路徑與摘要"
                        AppLanguage.ZH_CN -> "要求代理将代码写入工作区文件，仅在 <reply> 报告路径与摘要"
                        AppLanguage.EN -> "Instruct agent to write code files to workspace and only report paths in <reply>"
                    },
                    checked = s.saveCodeToWorkspaceInsteadOfReply
                ) { v -> vm.updateSettings { it.copy(saveCodeToWorkspaceInsteadOfReply = v) } }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.autoReviewerModelOverride,
                    onValueChange = { v -> vm.updateSettings { it.copy(autoReviewerModelOverride = v) } },
                    label = {
                        Text(
                            when (s.language) {
                                AppLanguage.ZH_TW -> "自動審查獨立 AI 模型（留空則與主模型相同）"
                                AppLanguage.ZH_CN -> "自动审查独立 AI 模型（留空则与主模型相同）"
                                AppLanguage.EN -> "Independent AI Reviewer Model (blank = main model)"
                            }
                        )
                    },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(title = strings.cardMemoryPrompt, icon = Icons.Rounded.Memory) {
                TextField(
                    value = s.userMemoryNotes,
                    onValueChange = { v -> vm.updateSettings { it.copy(userMemoryNotes = v) } },
                    label = { Text(strings.labelUserMemory) },
                    minLines = 3,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customSystemPrompt,
                    onValueChange = { v -> vm.updateSettings { it.copy(customSystemPrompt = v) } },
                    label = { Text(strings.labelCustomSystemPrompt) },
                    minLines = 3,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SettingsCategory.LINUX_WORKSPACE -> {
            SettingsCard(title = strings.cardWorkspaceStorage, icon = Icons.Rounded.FolderOpen) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.Inventory2,
                        label = strings.onboardPrivateWs,
                        secondary = s.workspaceMode != WorkspaceMode.APP_PRIVATE,
                        onClick = { vm.updateSettings { it.copy(workspaceMode = WorkspaceMode.APP_PRIVATE) } }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.CreateNewFolder,
                        label = strings.onboardPickFolder,
                        secondary = s.workspaceMode != WorkspaceMode.DEVICE_STORAGE,
                        onClick = onPickFolder
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${strings.labelActivePath}${vm.resolveWorkspaceDir().absolutePath}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                val hasAllFiles = vm.hasAllFilesAccess()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    MonoFilledButton(
                        icon = if (hasAllFiles) Icons.Rounded.VerifiedUser else Icons.Rounded.AdminPanelSettings,
                        label = when (s.language) {
                            AppLanguage.ZH_TW -> if (hasAllFiles) "已授權完整檔案存取權" else "授權 Android 完整檔案存取權"
                            AppLanguage.ZH_CN -> if (hasAllFiles) "已授权完整文件访问权" else "授权 Android 完整文件访问权"
                            AppLanguage.EN -> if (hasAllFiles) "All Files Access Granted" else "Grant All Files Access"
                        },
                        secondary = hasAllFiles,
                        onClick = { openAllFilesAccessSettings(context) }
                    )
                }
                MonoFilledButton(
                    icon = Icons.Rounded.CleaningServices,
                    label = strings.btnClearWorkspaceTemp,
                    secondary = true,
                    onClick = {
                        val count = vm.clearWorkspaceTempFiles()
                        onNotify(strings.toastClearedTemp.format(count))
                    }
                )
            }

            var editingEnvCard by remember { mutableStateOf<EnvProfileCard?>(null) }
            SettingsCard(
                title = when (s.language) {
                    AppLanguage.ZH_TW -> "ENV 環境變數卡片（<env>名稱</env>）"
                    AppLanguage.ZH_CN -> "ENV 环境变量卡片（<env>名称</env>）"
                    AppLanguage.EN -> "ENV Variable Cards (<env>name</env>)"
                },
                icon = Icons.Rounded.VpnKey
            ) {
                Text(
                    text = when (s.language) {
                        AppLanguage.ZH_TW -> "集中管理多組環境變數或密鑰；AI 只會看到卡片名稱，需要時呼叫 <env>卡片名稱</env> 即可安全注入本地 Shell 與 Python 環境。"
                        AppLanguage.ZH_CN -> "集中管理多组环境变量或密钥；AI 只会看到卡片名称，需要时调用 <env>卡片名称</env> 即可安全注入本地 Shell 与 Python 环境。"
                        AppLanguage.EN -> "Manage named ENV profiles. The agent only sees card names and loads them safely into Shell & Python via <env>name</env>."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                s.envCards.forEach { card ->
                    val keyCount = card.content.lines().count { l ->
                        val t = l.trim()
                        t.isNotEmpty() && !t.startsWith("#") && t.contains("=")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { editingEnvCard = card }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.name, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "<env>${card.name}</env> · $keyCount keys",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingEnvCard = card }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { vm.deleteEnvCard(card.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.Add,
                    label = when (s.language) {
                        AppLanguage.ZH_TW -> "新增 ENV 卡片"
                        AppLanguage.ZH_CN -> "新增 ENV 卡片"
                        AppLanguage.EN -> "Add ENV Card"
                    },
                    onClick = { editingEnvCard = EnvProfileCard(name = "", content = "") }
                )
            }

            editingEnvCard?.let { card ->
                var cardName by remember(card.id) { mutableStateOf(card.name) }
                var cardContent by remember(card.id) { mutableStateOf(card.content) }
                AlertDialog(
                    onDismissRequest = { editingEnvCard = null },
                    icon = { Icon(Icons.Rounded.VpnKey, null) },
                    title = {
                        Text(
                            when (s.language) {
                                AppLanguage.ZH_TW -> "編輯 ENV 卡片"
                                AppLanguage.ZH_CN -> "编辑 ENV 卡片"
                                AppLanguage.EN -> "Edit ENV Card"
                            }
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextField(
                                value = cardName,
                                onValueChange = { cardName = it },
                                label = {
                                    Text(
                                        when (s.language) {
                                            AppLanguage.ZH_TW -> "ENV 卡片名稱（例如 prod、cloudflare）"
                                            AppLanguage.ZH_CN -> "ENV 卡片名称（例如 prod、cloudflare）"
                                            AppLanguage.EN -> "ENV Card Name (e.g. prod, cloudflare)"
                                        }
                                    )
                                },
                                singleLine = true,
                                colors = monoTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextField(
                                value = cardContent,
                                onValueChange = { cardContent = it },
                                label = {
                                    Text(
                                        when (s.language) {
                                            AppLanguage.ZH_TW -> "ENV 內容（每行 KEY=VALUE）"
                                            AppLanguage.ZH_CN -> "ENV 内容（每行 KEY=VALUE）"
                                            AppLanguage.EN -> "ENV Content (KEY=VALUE per line)"
                                        }
                                    )
                                },
                                minLines = 5,
                                maxLines = 10,
                                colors = monoTextFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val trimmedName = cardName.trim()
                                if (trimmedName.isNotEmpty()) {
                                    vm.upsertEnvCard(card.copy(name = trimmedName, content = cardContent))
                                    editingEnvCard = null
                                }
                            }
                        ) { Text(strings.save) }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingEnvCard = null }) { Text(strings.cancel) }
                    }
                )
            }

            SettingsCard(title = strings.cardLinuxShell, icon = Icons.Rounded.Terminal) {
                SwitchRow(strings.swNetworkAccessTitle, strings.swNetworkAccessSub, s.networkAccessEnabled) { v ->
                    vm.updateSettings { it.copy(networkAccessEnabled = v) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.shellBinaryPath,
                    onValueChange = { v -> vm.updateSettings { it.copy(shellBinaryPath = v) } },
                    label = { Text(strings.labelShellBinary) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("/system/bin/sh", "/data/data/com.termux/files/usr/bin/bash", "/data/data/com.termux/files/usr/bin/zsh").forEach { path ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { vm.updateSettings { it.copy(shellBinaryPath = path) } }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(path.substringAfterLast('/'), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.httpProxyUrl,
                    onValueChange = { v -> vm.updateSettings { it.copy(httpProxyUrl = v) } },
                    label = { Text(strings.labelHttpProxy) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                SliderRow(strings.labelCommandTimeout, s.commandTimeoutSeconds.toFloat(), 15f..1800f, "${s.commandTimeoutSeconds}s") { v ->
                    vm.updateSettings { it.copy(commandTimeoutSeconds = v.roundToInt()) }
                }
                SliderRow(strings.labelMaxOutputChars, s.maxCommandOutputChars.toFloat(), 4000f..128000f, "${s.maxCommandOutputChars}") { v ->
                    vm.updateSettings { it.copy(maxCommandOutputChars = v.roundToInt()) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customEnvVarsRaw,
                    onValueChange = { v -> vm.updateSettings { it.copy(customEnvVarsRaw = v) } },
                    label = { Text(strings.labelEnvVars) },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.Troubleshoot,
                    label = strings.btnRefreshDiagnostics,
                    secondary = true,
                    onClick = { vm.refreshEnvDiagnostics() }
                )
                if (state.envDiagnostics.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.envDiagnostics,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(10.dp)
                    )
                }
            }
        }

        SettingsCategory.GITHUB -> {
            var showPat by remember { mutableStateOf(false) }
            var testingPat by remember { mutableStateOf(false) }
            var patResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

            SettingsCard(
                title = when (s.language) {
                    AppLanguage.ZH_TW -> "GitHub 個人存取權杖 (PAT)"
                    AppLanguage.ZH_CN -> "GitHub 个人访问令牌 (PAT)"
                    AppLanguage.EN -> "GitHub Personal Access Token (PAT)"
                },
                icon = Icons.Rounded.Key
            ) {
                Text(
                    text = when (s.language) {
                        AppLanguage.ZH_TW -> "安全儲存於 App 私有目錄，建議勾選所有倉庫權限（repo / workflow），供 AI 透過 <github> 標籤直接執行 clone、push、建倉、PR 與發版。"
                        AppLanguage.ZH_CN -> "安全存储于 App 私有目录，建议勾选所有仓库权限（repo / workflow），供 AI 通过 <github> 标签直接执行 clone、push、建仓、PR 与发版。"
                        AppLanguage.EN -> "Stored privately on-device. Grant full repository permissions (repo / workflow) so the agent can run <github> actions natively."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                TextField(
                    value = s.githubPat,
                    onValueChange = { v -> vm.updateSettings { it.copy(githubPat = v.trim()) } },
                    label = { Text("GitHub PAT (ghp_... / github_pat_...)") },
                    singleLine = true,
                    visualTransformation = if (showPat) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPat = !showPat }) {
                            Icon(if (showPat) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null)
                        }
                    },
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.githubDefaultOwner,
                    onValueChange = { v -> vm.updateSettings { it.copy(githubDefaultOwner = v.trim()) } },
                    label = {
                        Text(
                            when (s.language) {
                                AppLanguage.ZH_TW -> "預設 GitHub 帳號 / 組織名稱（選填）"
                                AppLanguage.ZH_CN -> "默认 GitHub 账号 / 组织名称（选填）"
                                AppLanguage.EN -> "Default GitHub Owner / Org (Optional)"
                            }
                        )
                    },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.githubDefaultBranch,
                    onValueChange = { v -> vm.updateSettings { it.copy(githubDefaultBranch = v.trim()) } },
                    label = {
                        Text(
                            when (s.language) {
                                AppLanguage.ZH_TW -> "預設分支名稱（預設 main）"
                                AppLanguage.ZH_CN -> "默认分支名称（默认 main）"
                                AppLanguage.EN -> "Default Branch (default: main)"
                            }
                        )
                    },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.VerifiedUser,
                        label = when (s.language) {
                            AppLanguage.ZH_TW -> "測試 PAT 連線與權限"
                            AppLanguage.ZH_CN -> "测试 PAT 连接与权限"
                            AppLanguage.EN -> "Test PAT Connection"
                        },
                        onClick = {
                            testingPat = true
                            patResult = null
                            vm.testGitHubPat(s.githubPat) { ok, info ->
                                testingPat = false
                                patResult = ok to info
                            }
                        }
                    )
                    if (testingPat) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else if (patResult != null) {
                        val (ok, msg) = patResult!!
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            SettingsCard(
                title = when (s.language) {
                    AppLanguage.ZH_TW -> "支援的 <github> 代理動作"
                    AppLanguage.ZH_CN -> "支持的 <github> 代理动作"
                    AppLanguage.EN -> "Supported <github> Agent Actions"
                },
                icon = Icons.Rounded.Code
            ) {
                Text(
                    text = "whoami · list_repos · create_repo · repo_info · clone · push · branches · create_branch · commits · read_file · write_file · issues · create_issue · pulls · create_pr · actions · releases · create_release · search_code",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsCategory.APPEARANCE -> {
            SettingsCard(title = strings.cardMonoTheme, icon = Icons.Rounded.Contrast) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { mode ->
                        val active = s.themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest)
                                .clickable { vm.updateSettings { it.copy(themeMode = mode) } }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                Localization.themeLabel(s.language, mode),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            SettingsCard(title = strings.cardMainBg, icon = Icons.Rounded.Wallpaper) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(icon = Icons.Rounded.Upload, label = strings.btnUploadBg, onClick = onPickBg)
                    if (s.customBackgroundPath.isNotBlank()) {
                        MonoFilledButton(
                            icon = Icons.Rounded.DeleteOutline,
                            label = strings.remove,
                            secondary = true,
                            onClick = { vm.clearCustomBackground() }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SliderRow(strings.labelBgOpacity, s.backgroundOpacity, 0.05f..1f, "${(s.backgroundOpacity * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(backgroundOpacity = v) }
                }
                SliderRow(strings.labelBgScrim, s.backgroundScrim, 0f..0.85f, "${(s.backgroundScrim * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(backgroundScrim = v) }
                }
                SliderRow(strings.labelBgBlur, s.backgroundBlurRadius, 0f..24f, "${s.backgroundBlurRadius.roundToInt()}dp") { v ->
                    vm.updateSettings { it.copy(backgroundBlurRadius = v) }
                }
            }

            SettingsCard(title = strings.cardTabletLayout, icon = Icons.Rounded.TabletAndroid) {
                SliderRow(strings.labelSidebarWidth, s.sidebarWidthFraction, 0.20f..0.35f, "${(s.sidebarWidthFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(sidebarWidthFraction = v) }
                }
                SliderRow(strings.labelInputMargin, s.inputHorizontalMarginFraction, 0.15f..0.25f, "${(s.inputHorizontalMarginFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(inputHorizontalMarginFraction = v) }
                }
                SliderRow(strings.labelMessageMaxWidth, s.messageMaxWidthDp.toFloat(), 640f..1200f, "${s.messageMaxWidthDp}dp") { v ->
                    vm.updateSettings { it.copy(messageMaxWidthDp = v.roundToInt()) }
                }
                SliderRow(strings.labelUiFontScale, s.uiFontScale, 0.85f..1.30f, "${"%.2f".format(s.uiFontScale)}x") { v ->
                    vm.updateSettings { it.copy(uiFontScale = v) }
                }
                SliderRow(strings.labelCodeFontSize, s.codeFontSizeSp, 10f..18f, "${s.codeFontSizeSp.roundToInt()}sp") { v ->
                    vm.updateSettings { it.copy(codeFontSizeSp = v) }
                }
                SwitchRow(strings.swCompactDensityTitle, strings.swCompactDensitySub, s.compactMessageDensity) { v ->
                    vm.updateSettings { it.copy(compactMessageDensity = v) }
                }
                SwitchRow(strings.swQuickStartersTitle, strings.swQuickStartersSub, s.showQuickStarterPrompts) { v ->
                    vm.updateSettings { it.copy(showQuickStarterPrompts = v) }
                }
                SwitchRow(strings.swModelBadgeTitle, strings.swModelBadgeSub, s.showModelBadgeOnReplies) { v ->
                    vm.updateSettings { it.copy(showModelBadgeOnReplies = v) }
                }
                SwitchRow(strings.swTimestampsTitle, strings.swTimestampsSub, s.showTimestampsOnMessages) { v ->
                    vm.updateSettings { it.copy(showTimestampsOnMessages = v) }
                }
                SwitchRow(strings.swStreamCursorTitle, strings.swStreamCursorSub, s.showStreamingCursor) { v ->
                    vm.updateSettings { it.copy(showStreamingCursor = v) }
                }
                SwitchRow(strings.swAutoExpandThinkTitle, strings.swAutoExpandThinkSub, s.autoExpandThinking) { v ->
                    vm.updateSettings { it.copy(autoExpandThinking = v) }
                }
                SwitchRow(strings.swAutoExpandWorkTitle, strings.swAutoExpandWorkSub, s.autoExpandWorking) { v ->
                    vm.updateSettings { it.copy(autoExpandWorking = v) }
                }
                SwitchRow(strings.swAutoExpandRunTitle, strings.swAutoExpandRunSub, s.autoExpandRunOutput) { v ->
                    vm.updateSettings { it.copy(autoExpandRunOutput = v) }
                }
                SwitchRow(strings.swKeepScreenOnTitle, strings.swKeepScreenOnSub, s.keepScreenOnWhileRunning) { v ->
                    vm.updateSettings { it.copy(keepScreenOnWhileRunning = v) }
                }
            }
        }

        SettingsCategory.INPUT_INTERACTION -> {
            SettingsCard(title = strings.cardInputKeyboard, icon = Icons.Rounded.Keyboard) {
                SwitchRow(strings.swEnterSendsTitle, strings.swEnterSendsSub, s.enterKeySendsOnHardwareKeyboard) { v ->
                    vm.updateSettings { it.copy(enterKeySendsOnHardwareKeyboard = v) }
                }
                SwitchRow(strings.swMidRunInjectTitle, strings.swMidRunInjectSub, s.enableMidRunInjection) { v ->
                    vm.updateSettings { it.copy(enableMidRunInjection = v) }
                }
                SwitchRow(strings.swAutoScrollTitle, strings.swAutoScrollSub, s.autoScrollWhileStreaming) { v ->
                    vm.updateSettings { it.copy(autoScrollWhileStreaming = v) }
                }
                SwitchRow(strings.swHapticTitle, strings.swHapticSub, s.hapticFeedbackEnabled) { v ->
                    vm.updateSettings { it.copy(hapticFeedbackEnabled = v) }
                }
                SliderRow(strings.labelAskMaxHeight, s.askWebViewMaxHeightDp.toFloat(), 200f..640f, "${s.askWebViewMaxHeightDp}dp") { v ->
                    vm.updateSettings { it.copy(askWebViewMaxHeightDp = v.roundToInt()) }
                }
            }
        }

        SettingsCategory.NOTIFICATIONS -> {
            SettingsCard(title = strings.cardNotifications, icon = Icons.Rounded.NotificationsActive) {
                SwitchRow(strings.swNotifyCompleteTitle, strings.swNotifyCompleteSub, s.notifyOnTaskComplete) { v ->
                    vm.updateSettings { it.copy(notifyOnTaskComplete = v) }
                }
                SwitchRow(strings.swNotifyApprovalTitle, strings.swNotifyApprovalSub, s.notifyOnApprovalNeeded) { v ->
                    vm.updateSettings { it.copy(notifyOnApprovalNeeded = v) }
                }
                SwitchRow(strings.swCompletionVibTitle, strings.swCompletionVibSub, s.subtleCompletionVibration) { v ->
                    vm.updateSettings { it.copy(subtleCompletionVibration = v) }
                }
            }
        }

        SettingsCategory.SECURITY_PRIVACY -> {
            SettingsCard(title = strings.cardSecurity, icon = Icons.Rounded.Security) {
                SwitchRow(strings.swRedactSecretsTitle, strings.swRedactSecretsSub, s.redactSecretsFromToolOutput) { v ->
                    vm.updateSettings { it.copy(redactSecretsFromToolOutput = v) }
                }
                SwitchRow(strings.swSecureScreenTitle, strings.swSecureScreenSub, s.secureScreenFlag) { v ->
                    vm.updateSettings { it.copy(secureScreenFlag = v) }
                }
                SwitchRow(strings.swEphemeralTitle, strings.swEphemeralSub, s.ephemeralSessionsByDefault) { v ->
                    vm.updateSettings { it.copy(ephemeralSessionsByDefault = v) }
                }
            }
        }

        SettingsCategory.LANGUAGE -> {
            SettingsCard(title = strings.cardInterfaceLang, icon = Icons.Rounded.Translate) {
                AppLanguage.entries.forEach { lang ->
                    val active = s.language == lang
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { vm.updateSettings { it.copy(language = lang) } }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Text(
                            lang.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (active) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            SettingsCard(title = strings.cardAgentLang, icon = Icons.Rounded.RecordVoiceOver) {
                listOf("auto" to strings.langAutoMatch, "zh-TW" to "繁體中文", "zh-CN" to "简体中文", "en" to "English").forEach { (code, label) ->
                    val active = s.agentResponseLanguage == code
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { vm.updateSettings { it.copy(agentResponseLanguage = code) } }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(6.dp))
                SwitchRow(strings.sw24hClockTitle, strings.sw24hClockSub, s.use24HourClock) { v ->
                    vm.updateSettings { it.copy(use24HourClock = v) }
                }
            }
        }

        SettingsCategory.BACKUP_STORAGE -> {
            SettingsCard(title = strings.cardPrivateStorage, icon = Icons.Rounded.Storage) {
                val kb = vm.totalSessionsStorageBytes() / 1024.0
                Text(
                    text = strings.labelSavedSessionsFmt.format(state.sessionSummaries.size, kb),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = strings.btnCopySessionsJson,
                        secondary = true,
                        onClick = { onCopyText(strings.toastSessionsCopied, vm.exportAllSessionsJson()) }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.DeleteSweep,
                        label = strings.btnClearAllHistory,
                        secondary = true,
                        onClick = onRequestClearHistory
                    )
                }
            }

            SettingsCard(title = strings.cardBackupRestore, icon = Icons.Rounded.SettingsBackupRestore) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.FileDownload,
                        label = strings.btnExportConfigNoKeys,
                        secondary = true,
                        onClick = { onCopyText(strings.toastConfigCopied, vm.exportConfigJson(includeSecrets = false)) }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.FileUpload,
                        label = strings.btnImportConfigJson,
                        secondary = true,
                        onClick = onOpenImportDialog
                    )
                }
            }

            SettingsCard(title = strings.cardOnboardingReset, icon = Icons.Rounded.RestartAlt) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.Explore,
                        label = strings.btnRerunOnboarding,
                        secondary = true,
                        onClick = { vm.reopenOnboarding() }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.Restore,
                        label = strings.btnResetAllSettings,
                        secondary = true,
                        onClick = { vm.resetAllSettings() }
                    )
                }
            }
        }

        SettingsCategory.DEVELOPER -> {
            SettingsCard(title = strings.cardDevDiag, icon = Icons.Rounded.BugReport) {
                SwitchRow(strings.swRawXmlTitle, strings.swRawXmlSub, s.debugShowRawXmlBlocks) { v ->
                    vm.updateSettings { it.copy(debugShowRawXmlBlocks = v) }
                }
                SwitchRow(strings.swTokenEstTitle, strings.swTokenEstSub, s.showTokenEstimateBadge) { v ->
                    vm.updateSettings { it.copy(showTokenEstimateBadge = v) }
                }
                SwitchRow(strings.swVerboseSseTitle, strings.swVerboseSseSub, s.verboseSseLogging) { v ->
                    vm.updateSettings { it.copy(verboseSseLogging = v) }
                }
                Spacer(Modifier.height(10.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.Preview,
                    label = strings.btnInspectPrompt,
                    secondary = true,
                    onClick = onOpenPromptPreview
                )
            }
        }

        SettingsCategory.ABOUT -> {
            SettingsCard(title = strings.appName, icon = Icons.Rounded.Terminal) {
                WusperLogoImage(modifier = Modifier.height(44.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    strings.labelVersionMeta.format(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "GitHub: https://github.com/wusui1325-dotcom/wusper-code",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.labelReleaseSigning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(strings.labelSupportedTags, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.supportedTagsDesc,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(valueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
