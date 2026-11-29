package com.wusper.code.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.wusper.code.core.auth.GoogleDriveOAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wusper.code.data.i18n.AppStrings
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.AppLanguage
import com.wusper.code.data.model.ToolCategory
import com.wusper.code.data.model.ToolConfig
import com.wusper.code.ui.onboarding.MonoFilledButton
import com.wusper.code.ui.onboarding.monoTextFieldColors
import com.wusper.code.ui.viewmodel.AppScreen
import com.wusper.code.ui.viewmodel.MainUiState
import com.wusper.code.ui.viewmodel.MainViewModel

@Composable
fun ToolsManagerScreen(
    vm: MainViewModel,
    state: MainUiState
) {
    val settings = state.settings
    val lang = settings.language
    val strings = Localization.of(lang)
    var editingTool by remember { mutableStateOf<ToolConfig?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Native Google Play Services AuthorizationClient launcher (uses Android Package Name + SHA-1 directly!)
    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(result.data)
            val token = authResult.accessToken
            val scopes = authResult.grantedScopes.joinToString(", ") { it.substringAfterLast('/') }
            if (!token.isNullOrBlank()) {
                vm.onGoogleDriveAccessTokenReceived(token, scopes)
            } else {
                vm.onGoogleDriveAuthError("No access token returned")
            }
        }.onFailure { e ->
            vm.onGoogleDriveAuthError(e.message ?: "Cancelled")
        }
    }

    fun launchNativeGoogleDriveAuth() {
        scope.launch {
            val oldToken = settings.tools.firstOrNull { it.category == ToolCategory.GOOGLE_DRIVE }?.apiKeyOrToken.orEmpty()
            // Evict stale Play Services token cache first so authorize() mints a fresh non-expired token!
            if (oldToken.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    GoogleDriveOAuth.clearCachedToken(context, oldToken)
                }
            }
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(
                    listOf(
                        Scope("https://www.googleapis.com/auth/drive.readonly"),
                        Scope("https://www.googleapis.com/auth/drive.file")
                    )
                )
                .build()

            Identity.getAuthorizationClient(context)
                .authorize(request)
                .addOnSuccessListener { authResult ->
                    if (authResult.hasResolution()) {
                        val pi = authResult.pendingIntent
                        if (pi != null) {
                            googleAuthLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                        }
                    } else {
                        val token = authResult.accessToken
                        val scopes = authResult.grantedScopes.joinToString(", ") { it.substringAfterLast('/') }
                        if (!token.isNullOrBlank()) {
                            vm.onGoogleDriveAccessTokenReceived(token, scopes)
                        }
                    }
                }
                .addOnFailureListener { e ->
                    vm.onGoogleDriveAuthError(e.message ?: "Google Play Services auth failed")
                }
        }
    }

    val builtins = remember(settings.tools) { settings.tools.filter { it.category == ToolCategory.BUILTIN } }
    val externals = remember(settings.tools) { settings.tools.filter { it.category != ToolCategory.BUILTIN } }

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
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.toolsManager, style = MaterialTheme.typography.headlineSmall)
                Text(
                    strings.toolsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!state.statusBanner.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { vm.clearStatusBanner() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(state.statusBanner.orEmpty(), style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(8.dp))
            }
            MonoFilledButton(
                icon = Icons.Rounded.Add,
                label = strings.addCustomTool,
                onClick = {
                    editingTool = ToolConfig(
                        name = "",
                        description = "",
                        category = ToolCategory.CUSTOM_HTTP,
                        enabled = true,
                        endpointUrl = "https://",
                        extraParam1 = "Authorization",
                        extraParam2 = "POST"
                    )
                }
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            item {
                Text(
                    strings.builtinCapabilities,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            items(builtins, key = { it.id }) { tool ->
                ToolRowCard(
                    tool = tool,
                    lang = lang,
                    strings = strings,
                    onToggle = { enabled -> vm.updateTool(tool.copy(enabled = enabled)) },
                    onConfigure = null
                )
            }

            item {
                Spacer(Modifier.height(10.dp))
                Text(
                    strings.externalIntegrations,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
            items(externals, key = { it.id }) { tool ->
                ToolRowCard(
                    tool = tool,
                    lang = lang,
                    strings = strings,
                    onToggle = { enabled -> vm.updateTool(tool.copy(enabled = enabled)) },
                    onConfigure = { editingTool = tool }
                )
            }
        }
    }

    editingTool?.let { tool ->
        ToolConfigDialog(
            initial = tool,
            lang = lang,
            strings = strings,
            onGoogleDriveSignIn = {
                editingTool = null
                launchNativeGoogleDriveAuth()
            },
            onDismiss = { editingTool = null },
            onSave = { updated ->
                vm.updateTool(updated)
                editingTool = null
            },
            onDelete = if (tool.category == ToolCategory.CUSTOM_HTTP && settings.tools.any { it.id == tool.id }) {
                {
                    vm.deleteCustomTool(tool.id)
                    editingTool = null
                }
            } else null
        )
    }
}

@Composable
private fun ToolRowCard(
    tool: ToolConfig,
    lang: AppLanguage,
    strings: AppStrings,
    onToggle: (Boolean) -> Unit,
    onConfigure: (() -> Unit)?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(enabled = onConfigure != null) { onConfigure?.invoke() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = toolIcon(tool),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(Localization.toolDisplayName(lang, tool), style = MaterialTheme.typography.titleSmall)
                if (tool.category != ToolCategory.BUILTIN && tool.apiKeyOrToken.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = strings.connectedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = Localization.toolDisplayDesc(lang, tool),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onConfigure != null) {
            IconButton(onClick = onConfigure) {
                Icon(Icons.Rounded.Tune, contentDescription = strings.configure)
            }
        }
        Switch(checked = tool.enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun ToolConfigDialog(
    initial: ToolConfig,
    lang: AppLanguage,
    strings: AppStrings,
    onGoogleDriveSignIn: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (ToolConfig) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var endpoint by remember { mutableStateOf(initial.endpointUrl) }
    var token by remember { mutableStateOf(initial.apiKeyOrToken) }
    var extra1 by remember { mutableStateOf(initial.extraParam1) }
    var extra2 by remember { mutableStateOf(initial.extraParam2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(toolIcon(initial), contentDescription = null) },
        title = {
            Text(
                if (initial.name.isBlank()) strings.dialogCustomToolTitle
                else Localization.toolDisplayName(lang, initial)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (initial.category == ToolCategory.CUSTOM_HTTP) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.labelToolName) },
                        singleLine = true,
                        colors = monoTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    TextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.labelToolDesc) },
                        colors = monoTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text(strings.labelToolEndpoint) },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial.category == ToolCategory.GOOGLE_DRIVE) {
                    MonoFilledButton(
                        icon = Icons.Rounded.Login,
                        label = when (lang) {
                            AppLanguage.ZH_TW -> "一鍵登入 Google Drive 帳號"
                            AppLanguage.ZH_CN -> "一键登录 Google Drive 账号"
                            AppLanguage.EN -> "Sign in with Google Drive"
                        },
                        onClick = onGoogleDriveSignIn
                    )
                }
                TextField(
                    value = token,
                    onValueChange = { token = it },
                    label = {
                        Text(
                            when (initial.category) {
                                ToolCategory.GOOGLE_DRIVE -> strings.labelDriveToken
                                ToolCategory.GITHUB -> strings.labelGithubPat
                                else -> strings.labelGenericApiKey
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                TextField(
                    value = extra1,
                    onValueChange = { extra1 = it },
                    label = {
                        Text(
                            when (initial.category) {
                                ToolCategory.GOOGLE_DRIVE -> strings.labelDriveFolderId
                                ToolCategory.GITHUB -> strings.labelGithubRepo
                                else -> strings.labelAuthHeader
                            }
                        )
                    },
                    singleLine = true,
                    colors = monoTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial.category == ToolCategory.CUSTOM_HTTP) {
                    TextField(
                        value = extra2,
                        onValueChange = { extra2 = it },
                        label = { Text(strings.labelHttpMethod) },
                        singleLine = true,
                        colors = monoTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.ifBlank { strings.dialogCustomToolTitle },
                            description = description.ifBlank { strings.dialogCustomToolTitle },
                            endpointUrl = endpoint.trim(),
                            apiKeyOrToken = token.trim(),
                            extraParam1 = extra1.trim(),
                            extraParam2 = extra2.trim()
                        )
                    )
                }
            ) { Text(strings.save) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(strings.delete, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(strings.cancel) }
            }
        }
    )
}

private fun toolIcon(tool: ToolConfig): ImageVector = when (tool.category) {
    ToolCategory.BUILTIN -> when (tool.id) {
        "builtin_linux" -> Icons.Rounded.Terminal
        "builtin_fs" -> Icons.Rounded.FolderCopy
        "builtin_network" -> Icons.Rounded.Public
        "builtin_subagent" -> Icons.Rounded.Hub
        else -> Icons.Rounded.Build
    }
    ToolCategory.GOOGLE_DRIVE -> Icons.Rounded.AddToDrive
    ToolCategory.GITHUB -> Icons.Rounded.Code
    ToolCategory.WEB_SEARCH -> Icons.Rounded.TravelExplore
    ToolCategory.CUSTOM_HTTP -> Icons.Rounded.Webhook
}
