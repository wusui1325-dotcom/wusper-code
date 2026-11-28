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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.AgentBlock
import com.wusper.code.data.model.AttachmentType
import com.wusper.code.data.model.BlockType
import com.wusper.code.data.model.ChatMessage
import com.wusper.code.data.model.MessageRole
import com.wusper.code.ui.components.FloatingInputBar
import com.wusper.code.ui.components.FoldedWorkProcessCard
import com.wusper.code.ui.components.MessageItemView
import com.wusper.code.ui.components.SidebarDrawer
import com.wusper.code.ui.components.WusperLogoImage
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
    LaunchedEffect(state.activeSession.messages.size, state.isAgentRunning, settings.autoScrollWhileStreaming) {
        val count = buildTimelineEntries(state.activeSession.messages).size
        if (count > 0 && settings.autoScrollWhileStreaming) {
            listState.animateScrollToItem(count - 1)
        }
    }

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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (settings.customBackgroundPath.isNotBlank() && File(settings.customBackgroundPath).exists()) {
                    val blurMod = if (settings.backgroundBlurRadius > 0.5f) {
                        Modifier.blur(settings.backgroundBlurRadius.dp)
                    } else Modifier
                    AsyncImage(
                        model = File(settings.customBackgroundPath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(blurMod)
                            .alpha(settings.backgroundOpacity.coerceIn(0.05f, 1f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = settings.backgroundScrim.coerceIn(0f, 0.85f)))
                    )
                }

                val messages = state.activeSession.messages
                if (messages.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 140.dp, start = 32.dp, end = 32.dp)
                    ) {
                        WusperLogoImage(
                            modifier = Modifier
                                .height(68.dp)
                                .widthIn(max = 280.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.emptyHeroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (settings.showQuickStarterPrompts) {
                            Spacer(Modifier.height(26.dp))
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
                    }
                } else {
                    val timeline = remember(messages) { buildTimelineEntries(messages) }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            top = 80.dp,
                            bottom = 180.dp,
                            start = 28.dp,
                            end = 28.dp
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = settings.messageMaxWidthDp.coerceIn(640, 1200).dp)
                            .align(Alignment.TopCenter)
                    ) {
                        items(timeline, key = { it.key }) { entry ->
                            when (entry) {
                                is TimelineEntry.Message -> MessageItemView(
                                    message = entry.message,
                                    strings = strings,
                                    settings = settings,
                                    onApproveBlock = { blockId, ok -> vm.approveBlock(blockId, ok) },
                                    onSubmitAsk = { blockId, payload -> vm.submitAskResponse(blockId, payload) }
                                )
                                is TimelineEntry.FoldedProcess -> FoldedWorkProcessCard(
                                    blocks = entry.blocks,
                                    strings = strings,
                                    settings = settings,
                                    onApproveBlock = { blockId, ok -> vm.approveBlock(blockId, ok) },
                                    onSubmitAsk = { blockId, payload -> vm.submitAskResponse(blockId, payload) }
                                )
                            }
                        }
                    }
                }

                // Top-Left Menu Button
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


private sealed interface TimelineEntry {
    val key: String
    data class Message(val message: ChatMessage) : TimelineEntry {
        override val key: String get() = message.id
    }
    data class FoldedProcess(override val key: String, val blocks: List<AgentBlock>) : TimelineEntry
}

private val FOLDABLE_TYPES = BlockType.entries.filter { it != BlockType.DONE }.toSet()

/**
 * Groups messages into segments delimited by assistant messages with hasDone == true.
 * Within every completed segment (between previous <done> and this <done>), all THINKING,
 * WORKING, and ASK blocks are folded into a single collapsible "展開工作過程" bar.
 */
private fun buildTimelineEntries(messages: List<ChatMessage>): List<TimelineEntry> {
    val entries = mutableListOf<TimelineEntry>()
    val segment = mutableListOf<ChatMessage>()

    fun flushCompletedSegment(doneAnchorId: String) {
        val foldedBlocks = mutableListOf<AgentBlock>()
        segment.forEach { msg ->
            if (msg.role == MessageRole.ASSISTANT) {
                foldedBlocks.addAll(msg.blocks.filter { it.type in FOLDABLE_TYPES })
            }
        }
        var insertedFoldBar = false
        segment.forEach { msg ->
            when (msg.role) {
                MessageRole.USER -> entries.add(TimelineEntry.Message(msg))
                MessageRole.SYSTEM_TOOL -> Unit
                MessageRole.ASSISTANT -> {
                    if (!insertedFoldBar && foldedBlocks.isNotEmpty()) {
                        entries.add(TimelineEntry.FoldedProcess("fold_$doneAnchorId", foldedBlocks.toList()))
                        insertedFoldBar = true
                    }
                    val remaining = msg.blocks.filter { it.type == BlockType.DONE && it.content.isNotBlank() }
                    if (remaining.isNotEmpty()) {
                        entries.add(TimelineEntry.Message(msg.copy(blocks = remaining)))
                    }
                }
            }
        }
        if (!insertedFoldBar && foldedBlocks.isNotEmpty()) {
            entries.add(TimelineEntry.FoldedProcess("fold_$doneAnchorId", foldedBlocks.toList()))
        }
        segment.clear()
    }

    for (msg in messages) {
        segment.add(msg)
        if (msg.role == MessageRole.ASSISTANT && msg.hasDone) {
            flushCompletedSegment(msg.id)
        }
    }

    // Any remaining in-progress messages (before <done>) render normally in real time
    for (msg in segment) {
        if (msg.role != MessageRole.SYSTEM_TOOL) {
            entries.add(TimelineEntry.Message(msg))
        }
    }

    return entries
}
