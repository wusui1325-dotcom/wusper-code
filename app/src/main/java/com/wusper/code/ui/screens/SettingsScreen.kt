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
    LANGUAGE(Icons.Rounded.Translate),
    DATA_PRIVACY(Icons.Rounded.Storage),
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
        SettingsCategory.LANGUAGE -> strings.catLanguage
        SettingsCategory.DATA_PRIVACY -> strings.catDataPrivacy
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
            Text(strings.settings, style = MaterialTheme.typography.headlineSmall)
        }

        // Responsive Tablet Two-Pane vs Compact Top-Tabs
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isTabletWide = maxWidth >= 680.dp

            if (isTabletWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Left Category Rail
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(240.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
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

                    // Right Scrollable Settings Detail Panel
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 32.dp)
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
                            onCopyExport = { json -> clipboard.setText(AnnotatedString(json)) }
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
                            onCopyExport = { json -> clipboard.setText(AnnotatedString(json)) }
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
    onCopyExport: (String) -> Unit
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

            SettingsCard(title = "Model & Sampling Parameters", icon = Icons.Rounded.Tune) {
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
                SliderRow("Temperature", s.temperature, 0f..1.5f, "${"%.2f".format(s.temperature)}") { v ->
                    vm.updateSettings { it.copy(temperature = v) }
                }
                SliderRow("Top-P", s.topP, 0.1f..1f, "${"%.2f".format(s.topP)}") { v ->
                    vm.updateSettings { it.copy(topP = v) }
                }
                SliderRow("Max Output Tokens", s.maxOutputTokens.toFloat(), 1024f..32768f, "${s.maxOutputTokens}") { v ->
                    vm.updateSettings { it.copy(maxOutputTokens = v.roundToInt()) }
                }
                SliderRow("Request Timeout (s)", s.requestTimeoutSeconds.toFloat(), 30f..600f, "${s.requestTimeoutSeconds}s") { v ->
                    vm.updateSettings { it.copy(requestTimeoutSeconds = v.roundToInt()) }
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
            SettingsCard(title = "Permissions & Safety", icon = Icons.Rounded.Shield) {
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
            }

            SettingsCard(title = "Autonomous Loop & Subagents", icon = Icons.Rounded.Hub) {
                SliderRow("Max Auto-Continue Steps", s.maxAgentSteps.toFloat(), 5f..100f, "${s.maxAgentSteps}") { v ->
                    vm.updateSettings { it.copy(maxAgentSteps = v.roundToInt()) }
                }
                SliderRow("Subagent Max Depth", s.subagentMaxDepth.toFloat(), 1f..5f, "${s.subagentMaxDepth}") { v ->
                    vm.updateSettings { it.copy(subagentMaxDepth = v.roundToInt()) }
                }
                SliderRow("Context Window (tokens)", s.contextWindowTokens.toFloat(), 16000f..512000f, "${s.contextWindowTokens}") { v ->
                    vm.updateSettings { it.copy(contextWindowTokens = v.roundToInt()) }
                }
                SliderRow("Auto-Compact Threshold", s.autoCompactThresholdPercent.toFloat(), 50f..95f, "${s.autoCompactThresholdPercent}%") { v ->
                    vm.updateSettings { it.copy(autoCompactThresholdPercent = v.roundToInt()) }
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
                    label = { Text("Persistent User Memory / Rules") },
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
            }

            SettingsCard(title = "Tablet Layout & Display", icon = Icons.Rounded.TabletAndroid) {
                SliderRow("Sidebar Width Ratio", s.sidebarWidthFraction, 0.20f..0.35f, "${(s.sidebarWidthFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(sidebarWidthFraction = v) }
                }
                SliderRow("Input Bar Side Margin", s.inputHorizontalMarginFraction, 0.15f..0.25f, "${(s.inputHorizontalMarginFraction * 100).roundToInt()}%") { v ->
                    vm.updateSettings { it.copy(inputHorizontalMarginFraction = v) }
                }
                SliderRow("UI Font Scale", s.uiFontScale, 0.85f..1.30f, "${"%.2f".format(s.uiFontScale)}x") { v ->
                    vm.updateSettings { it.copy(uiFontScale = v) }
                }
                SliderRow("Code Font Size", s.codeFontSizeSp, 10f..18f, "${s.codeFontSizeSp.roundToInt()}sp") { v ->
                    vm.updateSettings { it.copy(codeFontSizeSp = v) }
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
                SwitchRow("Keep Screen On While Running", "Prevent tablet sleep during long autonomous runs", s.keepScreenOnWhileRunning) { v ->
                    vm.updateSettings { it.copy(keepScreenOnWhileRunning = v) }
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

            SettingsCard(title = "Agent Default Response Language", icon = Icons.Rounded.RecordVoiceOver) {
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
            }
        }

        SettingsCategory.DATA_PRIVACY -> {
            SettingsCard(title = "Private App Storage", icon = Icons.Rounded.Storage) {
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
                        label = "Copy All Sessions JSON",
                        secondary = true,
                        onClick = { onCopyExport(vm.exportAllSessionsJson()) }
                    )
                    MonoFilledButton(
                        icon = Icons.Rounded.DeleteSweep,
                        label = "Clear All History",
                        secondary = true,
                        onClick = onRequestClearHistory
                    )
                }
            }

            SettingsCard(title = "Onboarding & Reset", icon = Icons.Rounded.RestartAlt) {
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

        SettingsCategory.ABOUT -> {
            SettingsCard(title = "Wusper Code", icon = Icons.Rounded.Terminal) {
                Text("Version ${BuildConfig.VERSION_NAME} (Open Source · MIT License)", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "GitHub: https://github.com/wusui1325-dotcom/wusper-code",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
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
