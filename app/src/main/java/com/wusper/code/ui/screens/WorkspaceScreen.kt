package com.wusper.code.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.AttachmentType
import com.wusper.code.ui.components.FloatingInputBar
import com.wusper.code.ui.components.MessageItemView
import com.wusper.code.ui.components.SidebarDrawer
import com.wusper.code.ui.onboarding.monoTextFieldColors
import com.wusper.code.ui.viewmodel.AppScreen
import com.wusper.code.ui.viewmodel.MainUiState
import com.wusper.code.ui.viewmodel.MainViewModel
import java.io.File

@Composable
fun WorkspaceScreen(
    vm: MainViewModel,
    state: MainUiState
) {
    val settings = state.settings
    val strings = Localization.of(settings.language)
    val clipboard = LocalClipboardManager.current

    var showAddSourceDialog by remember { mutableStateOf(false) }
    var sourceUrlInput by remember { mutableStateOf("") }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) vm.addAttachmentFromUri(uri, AttachmentType.IMAGE)
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.addAttachmentFromUri(uri, AttachmentType.FILE)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(state.activeSession.messages.size, state.isAgentRunning) {
        val count = state.activeSession.messages.size
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    // Push-Drawer Architecture: Sidebar slides in on the left (~25% width) and pushes the main screen to the right!
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val targetSidebarWidth = if (state.sidebarOpen) {
            (maxWidth * settings.sidebarWidthFraction.coerceIn(0.20f, 0.35f)).coerceIn(250.dp, 360.dp)
        } else {
            0.dp
        }
        val animatedSidebarWidth by animateDpAsState(
            targetValue = targetSidebarWidth,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "pushSidebarWidth"
        )

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Sliding Sidebar (~25% width)
            if (animatedSidebarWidth > 1.dp) {
                SidebarDrawer(
                    strings = strings,
                    summaries = state.sessionSummaries,
                    activeSessionId = state.activeSession.id,
                    onNewSession = { vm.createNewSession() },
                    onOpenTools = { vm.navigateTo(AppScreen.TOOLS) },
                    onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                    onSelectSession = { vm.openSession(it) },
                    onPinSession = { vm.togglePinSession(it) },
                    onDeleteSession = { vm.deleteSession(it) },
                    modifier = Modifier.width(animatedSidebarWidth)
                )
            }

            // Main Canvas (pushed to the right when sidebar opens)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Optional Custom Uploaded Background Image
                if (settings.customBackgroundPath.isNotBlank() && File(settings.customBackgroundPath).exists()) {
                    AsyncImage(
                        model = File(settings.customBackgroundPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(settings.backgroundOpacity.coerceIn(0.05f, 1f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = settings.backgroundScrim.coerceIn(0f, 0.85f)))
                    )
                }

                // Message Stream or Serene Mostly-Empty Main Canvas
                val messages = state.activeSession.messages
                if (messages.isEmpty()) {
                    // Mostly empty modern monochrome canvas
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 140.dp, start = 32.dp, end = 32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = strings.emptyHeroTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.emptyHeroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(22.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.widthIn(max = 680.dp)
                        ) {
                            QuickStarterChip(
                                icon = Icons.Rounded.FolderOpen,
                                text = strings.quickPrompt1,
                                onClick = { vm.sendOrInjectMessage(strings.quickPrompt1) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickStarterChip(
                                icon = Icons.Rounded.Code,
                                text = strings.quickPrompt2,
                                onClick = { vm.sendOrInjectMessage(strings.quickPrompt2) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = 72.dp,
                            bottom = 180.dp,
                            start = 28.dp,
                            end = 28.dp
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            MessageItemView(
                                message = msg,
                                strings = strings,
                                settings = settings,
                                onApproveBlock = { blockId, ok -> vm.approveBlock(blockId, ok) },
                                onSubmitAsk = { blockId, payload -> vm.submitAskResponse(blockId, payload) }
                            )
                        }
                    }
                }

                // Top-Left Menu Button (and minimal status pill if running)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                            .clickable { vm.toggleSidebar() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (state.sidebarOpen) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                            contentDescription = "Menu",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (state.isAgentRunning) {
                        Spacer(Modifier.width(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.running,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Bottom Floating Rounded-Rectangle Input Composer
                FloatingInputBar(
                    strings = strings,
                    settings = settings,
                    inputText = state.inputText,
                    attachments = state.pendingAttachments,
                    isAgentRunning = state.isAgentRunning,
                    isFetchingModels = state.isFetchingModels,
                    modelsError = state.modelsError,
                    onInputChange = { vm.updateInputText(it) },
                    onSendOrInject = { vm.sendOrInjectMessage() },
                    onStop = { vm.stopAgent() },
                    onPickMedia = { mediaPicker.launch("image/*") },
                    onPickFile = { filePicker.launch(arrayOf("*/*")) },
                    onAddSourceClick = { showAddSourceDialog = true },
                    onRemoveAttachment = { vm.removeAttachment(it) },
                    onPermissionSelected = { level -> vm.updateSettings { it.copy(permissionLevel = level) } },
                    onModelSelected = { model -> vm.updateSettings { it.copy(selectedModel = model) } },
                    onEffortSelected = { effort -> vm.updateSettings { it.copy(thinkingEffort = effort) } },
                    onRefreshModels = { vm.fetchModelsFromProvider() },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Add Source Dialog (URL / Workspace File / Clipboard)
    if (showAddSourceDialog) {
        AlertDialog(
            onDismissRequest = { showAddSourceDialog = false },
            icon = { Icon(Icons.Rounded.AddLink, contentDescription = null) },
            title = { Text(strings.addSource) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = sourceUrlInput,
                        onValueChange = { sourceUrlInput = it },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null) },
                        colors = monoTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable {
                                val clip = clipboard.getText()?.text.orEmpty()
                                if (clip.isNotBlank()) {
                                    vm.addSourceItem(
                                        name = "Clipboard (${clip.length} chars)",
                                        type = AttachmentType.SOURCE_WORKSPACE,
                                        uriOrPath = "clipboard://text",
                                        previewText = clip.take(3000)
                                    )
                                }
                                showAddSourceDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(strings.addSourceClipboard, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable {
                                val ws = vm.resolveWorkspaceDir()
                                vm.addSourceItem(
                                    name = "Workspace: ${ws.name}",
                                    type = AttachmentType.SOURCE_WORKSPACE,
                                    uriOrPath = ws.absolutePath
                                )
                                showAddSourceDialog = false
                            }
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(strings.addSourceWorkspace, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (sourceUrlInput.isNotBlank()) {
                            vm.addSourceItem(
                                name = sourceUrlInput.trim(),
                                type = AttachmentType.SOURCE_URL,
                                uriOrPath = sourceUrlInput.trim()
                            )
                            sourceUrlInput = ""
                        }
                        showAddSourceDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSourceDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun QuickStarterChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2
        )
    }
}
