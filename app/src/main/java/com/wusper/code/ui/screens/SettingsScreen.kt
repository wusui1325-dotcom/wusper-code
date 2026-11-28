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
import com.wusper.code.ui.components.WusperLogoImage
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
        SettingsCategory.APPEARANCE -> strings.catAppearance
        SettingsCategory.INPUT_INTERACTION -> when (settings.language) {
            AppLanguage.ZH_TW -> "輸入與互動"
            AppLanguage.ZH_CN -> "输入与交互"
            AppLanguage.EN -> "Input & Interaction"
        }
        SettingsCategory.NOTIFICATIONS -> when (settings.language) {
            AppLanguage.ZH_TW -> "通知與回饋"
            AppLanguage.ZH_CN -> "通知与反馈"
            AppLanguage.EN -> "Notifications"
        }
        SettingsCategory.SECURITY_PRIVACY -> when (settings.language) {
            AppLanguage.ZH_TW -> "安全與隱私"
            AppLanguage.ZH_CN -> "安全与隐私"
            AppLanguage.EN -> "Security & Privacy"
        }
        SettingsCategory.LANGUAGE -> strings.catLanguage
        SettingsCategory.BACKUP_STORAGE -> strings.catDataPrivacy
        SettingsCategory.DEVELOPER -> when (settings.language) {
            AppLanguage.ZH_TW -> "開發者與診斷"
            AppLanguage.ZH_CN -> "开发者与诊断"
            AppLanguage.EN -> "Developer & Debug"
        }
        SettingsCategory.ABOUT -> strings.catAbout
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header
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
            title = { Text("Clear all conversation history?") },
            text = { Text("This permanently deletes all saved sessions in private app storage.") },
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
            title = { Text("Import Configuration JSON") },
            text = {
                TextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    placeholder = { Text("Paste exported Wusper Code settings JSON...") },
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
                        feedbackToast = if (ok) "Config imported" else "Invalid JSON"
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
            title = { Text("Live Agent System Prompt") },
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
                    feedbackToast = "Prompt copied"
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

    when (category) {
        SettingsCategory.MODEL_API -> {
            SettingsCard(title = "API Provider & Endpoint", icon = Icons.Rounded.CloudQueue) {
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
                                preset.name,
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
                    label = { Text("Base URL") },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.apiKey,
                    onValueChange = { v -> vm.updateSettings { it.copy(apiKey = v) } },
                    label = { Text("API Key (BYOK)") },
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
                    label = { Text("Organization / Project ID (Optional)") },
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
                                proto.name,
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

            SettingsCard(title = "Model, Reasoning & Sampling", icon = Icons.Rounded.Tune) {
                TextField(
                    value = s.selectedModel,
                    onValueChange = { v -> vm.updateSettings { it.copy(selectedModel = v) } },
                    label = { Text("Active Model ID") },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.fallbackModel,
                    onValueChange = { v -> vm.updateSettings { it.copy(fallbackModel = v) } },
                    label = { Text("Fallback Model ID (Optional)") },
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
                SliderRow("Temperature", s.temperature, 0f..1.5f, "${"%.2f".format(s.temperature)}") { v ->
                    vm.updateSettings { it.copy(temperature = v) }
                }
                SliderRow("Top-P", s.topP, 0.1f..1f, "${"%.2f".format(s.topP)}") { v ->
                    vm.updateSettings { it.copy(topP = v) }
                }
                SliderRow("Frequency Penalty", s.frequencyPenalty, -2f..2f, "${"%.2f".format(s.frequencyPenalty)}") { v ->
                    vm.updateSettings { it.copy(frequencyPenalty = v) }
                }
                SliderRow("Presence Penalty", s.presencePenalty, -2f..2f, "${"%.2f".format(s.presencePenalty)}") { v ->
                    vm.updateSettings { it.copy(presencePenalty = v) }
                }
                SliderRow("Max Output Tokens", s.maxOutputTokens.toFloat(), 1024f..32768f, "${s.maxOutputTokens}") { v ->
                    vm.updateSettings { it.copy(maxOutputTokens = v.roundToInt()) }
                }
                SliderRow("Request Timeout (s)", s.requestTimeoutSeconds.toFloat(), 30f..600f, "${s.requestTimeoutSeconds}s") { v ->
                    vm.updateSettings { it.copy(requestTimeoutSeconds = v.roundToInt()) }
                }
                SliderRow("Auto-Retry on 429 / 5xx", s.maxApiRetries.toFloat(), 0f..5f, "${s.maxApiRetries}") { v ->
                    vm.updateSettings { it.copy(maxApiRetries = v.roundToInt()) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customHeadersRaw,
                    onValueChange = { v -> vm.updateSettings { it.copy(customHeadersRaw = v) } },
                    label = { Text("Custom HTTP Headers (Header: Value per line)") },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SettingsCategory.AGENT_HARNESS -> {
            SettingsCard(title = "Permissions & Command Policies", icon = Icons.Rounded.Shield) {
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
                    label = { Text("Auto-Review Safe Commands Whitelist (CSV)") },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.blockedCommandsBlacklist,
                    onValueChange = { v -> vm.updateSettings { it.copy(blockedCommandsBlacklist = v) } },
                    label = { Text("Hard-Blocked Dangerous Commands Blacklist (CSV)") },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(title = "Autonomous Loop, Context & Subagents", icon = Icons.Rounded.Hub) {
                SwitchRow("Auto-Continue Until <done>", "Allow agent to continue multi-step execution whenever <done> is absent", s.autoContinueWithoutDone) { v ->
                    vm.updateSettings { it.copy(autoContinueWithoutDone = v) }
                }
                SliderRow("Max Auto-Continue Steps", s.maxAgentSteps.toFloat(), 5f..100f, "${s.maxAgentSteps}") { v ->
                    vm.updateSettings { it.copy(maxAgentSteps = v.roundToInt()) }
                }
                SliderRow("Subagent Max Recursion Depth", s.subagentMaxDepth.toFloat(), 1f..5f, "${s.subagentMaxDepth}") { v ->
                    vm.updateSettings { it.copy(subagentMaxDepth = v.roundToInt()) }
                }
                SliderRow("Context Window Budget (tokens)", s.contextWindowTokens.toFloat(), 16000f..512000f, "${s.contextWindowTokens}") { v ->
                    vm.updateSettings { it.copy(contextWindowTokens = v.roundToInt()) }
                }
                SliderRow("Auto-Compact Threshold", s.autoCompactThresholdPercent.toFloat(), 50f..95f, "${s.autoCompactThresholdPercent}%") { v ->
                    vm.updateSettings { it.copy(autoCompactThresholdPercent = v.roundToInt()) }
                }
                SwitchRow("Inject Workspace File Tree", "Include directory tree snapshot in system context", s.includeWorkspaceTreeInContext) { v ->
                    vm.updateSettings { it.copy(includeWorkspaceTreeInContext = v) }
                }
                SliderRow("Workspace Tree Scan Depth", s.workspaceTreeMaxDepth.toFloat(), 1f..5f, "${s.workspaceTreeMaxDepth}") { v ->
                    vm.updateSettings { it.copy(workspaceTreeMaxDepth = v.roundToInt()) }
                }
                SwitchRow("Inject Linux Diagnostics", "Provide OS, shell, and available CLI tools to agent", s.includeLinuxDiagnosticsInContext) { v ->
                    vm.updateSettings { it.copy(includeLinuxDiagnosticsInContext = v) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.subagentModelOverride,
                    onValueChange = { v -> vm.updateSettings { it.copy(subagentModelOverride = v) } },
                    label = { Text("Subagent Model Override (blank = same as main)") },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            SettingsCard(title = "Memory & Custom System Prompt", icon = Icons.Rounded.Memory) {
                TextField(
                    value = s.userMemoryNotes,
                    onValueChange = { v -> vm.updateSettings { it.copy(userMemoryNotes = v) } },
                    label = { Text("Persistent User Memory / Coding Rules") },
                    minLines = 3,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customSystemPrompt,
                    onValueChange = { v -> vm.updateSettings { it.copy(customSystemPrompt = v) } },
                    label = { Text("Custom System Prompt Appendix") },
                    minLines = 3,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        SettingsCategory.LINUX_WORKSPACE -> {
            SettingsCard(title = "Workspace Storage", icon = Icons.Rounded.FolderOpen) {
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
                    text = "Active Path: ${vm.resolveWorkspaceDir().absolutePath}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.CleaningServices,
                    label = "Clear Workspace Temp & Attachments",
                    secondary = true,
                    onClick = {
                        val count = vm.clearWorkspaceTempFiles()
                        onNotify("Cleared $count temp files")
                    }
                )
            }

            SettingsCard(title = "Local Linux Shell & Network", icon = Icons.Rounded.Terminal) {
                SwitchRow("Agent Network Access", "Enable <fetch>, external tools, and networked shell commands", s.networkAccessEnabled) { v ->
                    vm.updateSettings { it.copy(networkAccessEnabled = v) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.shellBinaryPath,
                    onValueChange = { v -> vm.updateSettings { it.copy(shellBinaryPath = v) } },
                    label = { Text("Shell Binary Path") },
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
                    label = { Text("HTTP / SOCKS Proxy URL (Optional)") },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                SliderRow("Command Timeout (s)", s.commandTimeoutSeconds.toFloat(), 10f..300f, "${s.commandTimeoutSeconds}s") { v ->
                    vm.updateSettings { it.copy(commandTimeoutSeconds = v.roundToInt()) }
                }
                SliderRow("Max Output Chars", s.maxCommandOutputChars.toFloat(), 2000f..64000f, "${s.maxCommandOutputChars}") { v ->
                    vm.updateSettings { it.copy(maxCommandOutputChars = v.roundToInt()) }
                }
                Spacer(Modifier.height(8.dp))
                TextField(
                    value = s.customEnvVarsRaw,
                    onValueChange = { v -> vm.updateSettings { it.copy(customEnvVarsRaw = v) } },
                    label = { Text("Environment Variables (KEY=VALUE per line)") },
                    minLines = 2,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.Troubleshoot,
                    label = "Refresh Environment Diagnostics",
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

        SettingsCategory.APPEARANCE -> {
            SettingsCard(title = "Monochrome Theme", icon = Icons.Rounded.Contrast) {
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
                                mode.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            SettingsCard(title = "Main Screen Background", icon = Icons.Rounded.Wallpaper) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(icon = Icons.Rounded.Upload, label = "Upload Background", onClick = onPickBg)
                    if (s.customBackgroundPath.isNotBlank()) {
                        MonoFilledButton(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "Remove",
                            secondary = true,
                            onClick = { vm.clearCustomBackground() }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SliderRow("Background Opacity", s.backgroundOpacity, 0.05f..1f, "${(s.backgroundOpacity * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(backgroundOpacity = v) }
                }
                SliderRow("Background Scrim Dimming", s.backgroundScrim, 0f..0.85f, "${(s.backgroundScrim * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(backgroundScrim = v) }
                }
                SliderRow("Background Blur Radius", s.backgroundBlurRadius, 0f..24f, "${s.backgroundBlurRadius.roundToInt()}dp") { v ->
                    vm.updateSettings { it.copy(backgroundBlurRadius = v) }
                }
            }

            SettingsCard(title = "Tablet Layout & Typography", icon = Icons.Rounded.TabletAndroid) {
                SliderRow("Sidebar Width Ratio", s.sidebarWidthFraction, 0.20f..0.35f, "${(s.sidebarWidthFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(sidebarWidthFraction = v) }
                }
                SliderRow("Input Bar Side Margin", s.inputHorizontalMarginFraction, 0.15f..0.25f, "${(s.inputHorizontalMarginFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(inputHorizontalMarginFraction = v) }
                }
                SliderRow("Message Stream Max Width", s.messageMaxWidthDp.toFloat(), 640f..1200f, "${s.messageMaxWidthDp}dp") { v ->
                    vm.updateSettings { it.copy(messageMaxWidthDp = v.roundToInt()) }
                }
                SliderRow("UI Font Scale", s.uiFontScale, 0.85f..1.30f, "${"%.2f".format(s.uiFontScale)}x") { v ->
                    vm.updateSettings { it.copy(uiFontScale = v) }
                }
                SliderRow("Code Font Size", s.codeFontSizeSp, 10f..18f, "${s.codeFontSizeSp.roundToInt()}sp") { v ->
                    vm.updateSettings { it.copy(codeFontSizeSp = v) }
                }
                SwitchRow("Compact Message Density", "Tighter vertical rhythm for long coding sessions", s.compactMessageDensity) { v ->
                    vm.updateSettings { it.copy(compactMessageDensity = v) }
                }
                SwitchRow("Show Quick Starter Prompts", "Display starter chips on empty main canvas", s.showQuickStarterPrompts) { v ->
                    vm.updateSettings { it.copy(showQuickStarterPrompts = v) }
                }
                SwitchRow("Show Model Badge on Replies", "Display which model generated each assistant turn", s.showModelBadgeOnReplies) { v ->
                    vm.updateSettings { it.copy(showModelBadgeOnReplies = v) }
                }
                SwitchRow("Show Timestamps on Messages", "Show send/completion time beside bubbles", s.showTimestampsOnMessages) { v ->
                    vm.updateSettings { it.copy(showTimestampsOnMessages = v) }
                }
                SwitchRow("Show Streaming Cursor", "Display live cursor indicator while streaming <reply>", s.showStreamingCursor) { v ->
                    vm.updateSettings { it.copy(showStreamingCursor = v) }
                }
                SwitchRow("Auto-Expand <thinking>", "Expand reasoning blocks automatically (default hidden)", s.autoExpandThinking) { v ->
                    vm.updateSettings { it.copy(autoExpandThinking = v) }
                }
                SwitchRow("Auto-Expand <working>", "Expand working progress blocks automatically (default hidden)", s.autoExpandWorking) { v ->
                    vm.updateSettings { it.copy(autoExpandWorking = v) }
                }
                SwitchRow("Auto-Expand <run> Output", "Keep command terminal output expanded by default", s.autoExpandRunOutput) { v ->
                    vm.updateSettings { it.copy(autoExpandRunOutput = v) }
                }
                SwitchRow("Keep Screen On While Running", "Prevent tablet sleep during long autonomous runs", s.keepScreenOnWhileRunning) { v ->
                    vm.updateSettings { it.copy(keepScreenOnWhileRunning = v) }
                }
            }
        }

        SettingsCategory.INPUT_INTERACTION -> {
            SettingsCard(title = "Composer & Hardware Keyboard", icon = Icons.Rounded.Keyboard) {
                SwitchRow("Enter Sends on Hardware Keyboard", "Press Enter to send (Shift+Enter for newline) on tablet keyboards", s.enterKeySendsOnHardwareKeyboard) { v ->
                    vm.updateSettings { it.copy(enterKeySendsOnHardwareKeyboard = v) }
                }
                SwitchRow("Enable Mid-Run Injection / Steering", "Typing while agent runs turns Stop into Send to inject instructions", s.enableMidRunInjection) { v ->
                    vm.updateSettings { it.copy(enableMidRunInjection = v) }
                }
                SwitchRow("Auto-Scroll While Streaming", "Keep conversation pinned to the latest streaming tokens", s.autoScrollWhileStreaming) { v ->
                    vm.updateSettings { it.copy(autoScrollWhileStreaming = v) }
                }
                SwitchRow("Haptic Feedback", "Subtle tactile feedback on actions and approvals", s.hapticFeedbackEnabled) { v ->
                    vm.updateSettings { it.copy(hapticFeedbackEnabled = v) }
                }
                SliderRow("HTML <ask> Card Max Height", s.askWebViewMaxHeightDp.toFloat(), 200f..640f, "${s.askWebViewMaxHeightDp}dp") { v ->
                    vm.updateSettings { it.copy(askWebViewMaxHeightDp = v.roundToInt()) }
                }
            }
        }

        SettingsCategory.NOTIFICATIONS -> {
            SettingsCard(title = "Agent Alerts & Feedback", icon = Icons.Rounded.NotificationsActive) {
                SwitchRow("Notify on Task Completion", "Alert when a multi-step agent run emits <done>", s.notifyOnTaskComplete) { v ->
                    vm.updateSettings { it.copy(notifyOnTaskComplete = v) }
                }
                SwitchRow("Notify on Approval or <ask>", "Alert when the agent pauses waiting for your review or HTML reply", s.notifyOnApprovalNeeded) { v ->
                    vm.updateSettings { it.copy(notifyOnApprovalNeeded = v) }
                }
                SwitchRow("Subtle Completion Vibration", "Short pulse when background execution finishes", s.subtleCompletionVibration) { v ->
                    vm.updateSettings { it.copy(subtleCompletionVibration = v) }
                }
            }
        }

        SettingsCategory.SECURITY_PRIVACY -> {
            SettingsCard(title = "App Privacy & Secret Protection", icon = Icons.Rounded.Security) {
                SwitchRow("Redact Secrets from Command Output", "Mask API keys, GitHub PATs, and Bearer tokens before feeding stdout back to LLM", s.redactSecretsFromToolOutput) { v ->
                    vm.updateSettings { it.copy(redactSecretsFromToolOutput = v) }
                }
                SwitchRow("Block Screenshots & Recents Preview", "Enforce Android FLAG_SECURE across the app window", s.secureScreenFlag) { v ->
                    vm.updateSettings { it.copy(secureScreenFlag = v) }
                }
                SwitchRow("Ephemeral / Incognito Sessions by Default", "Keep conversations in memory only without writing to private disk", s.ephemeralSessionsByDefault) { v ->
                    vm.updateSettings { it.copy(ephemeralSessionsByDefault = v) }
                }
            }
        }

        SettingsCategory.LANGUAGE -> {
            SettingsCard(title = "Interface Language", icon = Icons.Rounded.Translate) {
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

            SettingsCard(title = "Agent Language & Time Format", icon = Icons.Rounded.RecordVoiceOver) {
                listOf("auto" to "Auto (Match User)", "zh-TW" to "繁體中文", "zh-CN" to "简体中文", "en" to "English").forEach { (code, label) ->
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
                SwitchRow("Use 24-Hour Clock", "Format session timestamps in 24-hour notation", s.use24HourClock) { v ->
                    vm.updateSettings { it.copy(use24HourClock = v) }
                }
            }
        }

        SettingsCategory.BACKUP_STORAGE -> {
            SettingsCard(title = "Private App Storage & Sessions", icon = Icons.Rounded.Storage) {
                val kb = vm.totalSessionsStorageBytes() / 1024.0
                Text(
                    text = "Saved Sessions: ${state.sessionSummaries.size} (${"%.1f".format(kb)} KB in private storage)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Copy Sessions JSON",
                        secondary = true,
                        onClick = { onCopyText("Sessions JSON copied", vm.exportAllSessionsJson()) }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.DeleteSweep,
                        label = "Clear All History",
                        secondary = true,
                        onClick = onRequestClearHistory
                    )
                }
            }

            SettingsCard(title = "Configuration Backup & Restore", icon = Icons.Rounded.SettingsBackupRestore) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.FileDownload,
                        label = "Export Config (No Keys)",
                        secondary = true,
                        onClick = { onCopyText("Sanitized config copied", vm.exportConfigJson(includeSecrets = false)) }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.FileUpload,
                        label = "Import Config JSON",
                        secondary = true,
                        onClick = onOpenImportDialog
                    )
                }
            }

            SettingsCard(title = "Onboarding & Factory Reset", icon = Icons.Rounded.RestartAlt) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoFilledButton(
                        icon = Icons.Rounded.Explore,
                        label = "Re-run Onboarding Wizard",
                        secondary = true,
                        onClick = { vm.reopenOnboarding() }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.Restore,
                        label = "Reset All Settings",
                        secondary = true,
                        onClick = { vm.resetAllSettings() }
                    )
                }
            }
        }

        SettingsCategory.DEVELOPER -> {
            SettingsCard(title = "Harness Diagnostics & Debugging", icon = Icons.Rounded.BugReport) {
                SwitchRow("Show Raw XML Tag Debug View", "Display raw protocol tag boundaries for debugging custom prompts", s.debugShowRawXmlBlocks) { v ->
                    vm.updateSettings { it.copy(debugShowRawXmlBlocks = v) }
                }
                SwitchRow("Show Token / Character Estimate", "Display approximate context size badge", s.showTokenEstimateBadge) { v ->
                    vm.updateSettings { it.copy(showTokenEstimateBadge = v) }
                }
                SwitchRow("Verbose SSE Stream Logging", "Log raw streaming chunks to Android Logcat", s.verboseSseLogging) { v ->
                    vm.updateSettings { it.copy(verboseSseLogging = v) }
                }
                Spacer(Modifier.height(10.dp))
                MonoFilledButton(
                    icon = Icons.Rounded.Preview,
                    label = "Inspect Live System Prompt",
                    secondary = true,
                    onClick = onOpenPromptPreview
                )
            }
        }

        SettingsCategory.ABOUT -> {
            SettingsCard(title = "Wusper Code", icon = Icons.Rounded.Terminal) {
                WusperLogoImage(modifier = Modifier.height(44.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) · MIT Open Source",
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
                    "Release Signing: Fixed PKCS12 Keystore (wusper-code-release)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text("Supported Agent Streaming Tags:", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "<thinking>, <working>, <reply>, <run>, <subagent>, <ask> (HTML WebView), <read>, <write>, <edit>, <fetch>, <tool>, <done> (discarded termination signal)",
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
