package com.wusper.code.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.*
import com.wusper.code.ui.components.permissionIcon
import com.wusper.code.ui.viewmodel.MainUiState
import com.wusper.code.ui.viewmodel.MainViewModel

@Composable
fun OnboardingScreen(
    vm: MainViewModel,
    state: MainUiState
) {
    val settings = state.settings
    val strings = Localization.of(settings.language)
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 5
    var showKey by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) vm.onWorkspaceFolderPicked(uri)
    }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.onBackgroundImagePicked(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            // Top Brand & Progress Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${step + 1} / $totalSteps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { vm.completeOnboarding() }) {
                    Text(strings.skip, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Flat monochrome segmented step bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (i in 0 until totalSteps) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (i <= step) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Scrollable Step Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (step) {
                    // STEP 0: Language
                    0 -> {
                        Text(strings.onboardWelcomeTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            strings.onboardWelcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(strings.onboardLangTitle, style = MaterialTheme.typography.titleSmall)
                        AppLanguage.entries.forEach { lang ->
                            SelectableMonoCard(
                                icon = Icons.Rounded.Translate,
                                title = lang.displayName,
                                subtitle = lang.code,
                                selected = settings.language == lang,
                                onClick = { vm.updateSettings { it.copy(language = lang) } }
                            )
                        }
                    }

                    // STEP 1: BYOK + Provider + Endpoint Preview
                    1 -> {
                        Text(strings.onboardByokTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            strings.onboardByokSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Provider preset grid (2 columns)
                        val rows = ProviderPresets.all.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { preset ->
                                    val selected = settings.providerId == preset.id
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainer
                                            )
                                            .clickable {
                                                vm.updateSettings {
                                                    it.copy(
                                                        providerId = preset.id,
                                                        apiBaseUrl = if (preset.id == "custom" && it.apiBaseUrl.isNotBlank()) it.apiBaseUrl else preset.baseUrl,
                                                        apiProtocol = preset.protocol,
                                                        selectedModel = preset.defaultModel.ifBlank { it.selectedModel }
                                                    )
                                                }
                                            }
                                            .padding(14.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (preset.id == "custom") Icons.Rounded.Link else Icons.Rounded.CloudQueue,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = preset.baseUrl,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }

                        // Endpoint Link Input + Live Preview
                        Text(strings.onboardEndpointPreview, style = MaterialTheme.typography.labelMedium)
                        TextField(
                            value = settings.apiBaseUrl,
                            onValueChange = { url -> vm.updateSettings { it.copy(apiBaseUrl = url) } },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                            colors = monoTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val endpointSuffix = if (settings.apiProtocol == ApiProtocol.ANTHROPIC) "/messages" else "/chat/completions"
                        Text(
                            text = "POST ${settings.apiBaseUrl.trimEnd('/')}$endpointSuffix",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // API Key Input
                        Text(strings.onboardApiKey, style = MaterialTheme.typography.labelMedium)
                        TextField(
                            value = settings.apiKey,
                            onValueChange = { key -> vm.updateSettings { it.copy(apiKey = key) } },
                            singleLine = true,
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            colors = monoTextFieldColors(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Test Connection & Fetch Models
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MonoFilledButton(
                                icon = Icons.Rounded.Sync,
                                label = strings.testConnection,
                                onClick = { vm.fetchModelsFromProvider() }
                            )
                            if (state.isFetchingModels) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else if (state.modelsError != null) {
                                Text(
                                    text = "${strings.connectionFailed}: ${state.modelsError}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            } else if (settings.cachedModels.isNotEmpty()) {
                                Text(
                                    text = "${strings.connectionOk} (${settings.cachedModels.size} models)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // STEP 2: Workspace Selection
                    2 -> {
                        Text(strings.onboardWorkspaceTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            strings.onboardWorkspaceSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SelectableMonoCard(
                            icon = Icons.Rounded.Inventory2,
                            title = strings.onboardPrivateWs,
                            subtitle = strings.onboardPrivateWsDesc,
                            selected = settings.workspaceMode == WorkspaceMode.APP_PRIVATE,
                            onClick = { vm.updateSettings { it.copy(workspaceMode = WorkspaceMode.APP_PRIVATE) } }
                        )
                        SelectableMonoCard(
                            icon = Icons.Rounded.FolderOpen,
                            title = strings.onboardDeviceWs,
                            subtitle = if (settings.customWorkspaceDisplayPath.isNotBlank()) {
                                settings.customWorkspaceDisplayPath
                            } else strings.onboardDeviceWsDesc,
                            selected = settings.workspaceMode == WorkspaceMode.DEVICE_STORAGE,
                            onClick = { folderPicker.launch(null) }
                        )
                        if (settings.workspaceMode == WorkspaceMode.DEVICE_STORAGE) {
                            MonoFilledButton(
                                icon = Icons.Rounded.CreateNewFolder,
                                label = strings.onboardPickFolder,
                                onClick = { folderPicker.launch(null) }
                            )
                        }
                    }

                    // STEP 3: Permissions & Network
                    3 -> {
                        Text(strings.onboardPermTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            strings.onboardPermSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PermissionLevel.entries.forEach { level ->
                            SelectableMonoCard(
                                icon = permissionIcon(level),
                                title = Localization.permissionName(settings.language, level),
                                subtitle = Localization.permissionDesc(settings.language, level),
                                selected = settings.permissionLevel == level,
                                onClick = { vm.updateSettings { it.copy(permissionLevel = level) } }
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Agent Network Access", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Allow <fetch>, web tools, and networked Linux commands",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.networkAccessEnabled,
                                onCheckedChange = { enabled -> vm.updateSettings { it.copy(networkAccessEnabled = enabled) } }
                            )
                        }
                    }

                    // STEP 4: Theme & Custom Background
                    4 -> {
                        Text(strings.onboardThemeTitle, style = MaterialTheme.typography.headlineMedium)
                        Text(
                            strings.onboardThemeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                                Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode),
                                Triple(ThemeMode.AMOLED, "AMOLED", Icons.Rounded.Contrast),
                                Triple(ThemeMode.SYSTEM, "Auto", Icons.Rounded.BrightnessAuto)
                            ).forEach { (mode, label, icon) ->
                                val active = settings.themeMode == mode
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable { vm.updateSettings { it.copy(themeMode = mode) } }
                                        .padding(vertical = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MonoFilledButton(
                                icon = Icons.Rounded.Wallpaper,
                                label = "Upload Background Image",
                                onClick = { bgPicker.launch("image/*") }
                            )
                            if (settings.customBackgroundPath.isNotBlank()) {
                                MonoFilledButton(
                                    icon = Icons.Rounded.HideImage,
                                    label = "Clear",
                                    secondary = true,
                                    onClick = { vm.clearCustomBackground() }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Bottom Navigation Controls
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (step > 0) {
                    MonoFilledButton(
                        icon = Icons.Rounded.ArrowBack,
                        label = strings.back,
                        secondary = true,
                        onClick = { step-- }
                    )
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                if (step < totalSteps - 1) {
                    MonoFilledButton(
                        icon = Icons.Rounded.ArrowForward,
                        label = strings.next,
                        onClick = { step++ }
                    )
                } else {
                    MonoFilledButton(
                        icon = Icons.Rounded.RocketLaunch,
                        label = strings.finish,
                        onClick = { vm.completeOnboarding() }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableMonoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val sub = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = fg)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = sub)
            }
        }
        if (selected) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun MonoFilledButton(
    icon: ImageVector,
    label: String,
    secondary: Boolean = false,
    onClick: () -> Unit
) {
    val bg = if (secondary) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primary
    val fg = if (secondary) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
fun monoTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
)
