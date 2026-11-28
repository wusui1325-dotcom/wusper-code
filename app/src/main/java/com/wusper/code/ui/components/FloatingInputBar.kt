package com.wusper.code.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wusper.code.data.i18n.AppStrings
import com.wusper.code.data.i18n.Localization
import com.wusper.code.data.model.*

private enum class ActiveUpwardMenu {
    NONE,
    ATTACH,
    PERMISSION,
    MODEL_EFFORT
}

@Composable
fun FloatingInputBar(
    strings: AppStrings,
    settings: AppSettings,
    inputText: String,
    attachments: List<AttachmentItem>,
    isAgentRunning: Boolean,
    isFetchingModels: Boolean,
    modelsError: String?,
    onInputChange: (String) -> Unit,
    onSendOrInject: () -> Unit,
    onStop: () -> Unit,
    onPickMedia: () -> Unit,
    onPickFile: () -> Unit,
    onAddSourceClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onPermissionSelected: (PermissionLevel) -> Unit,
    onModelSelected: (String) -> Unit,
    onEffortSelected: (ThinkingEffort) -> Unit,
    onRefreshModels: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMenu by remember { mutableStateOf(ActiveUpwardMenu.NONE) }
    var modelFilter by remember { mutableStateOf("") }

    // Dynamic Send vs Stop vs Inject logic:
    // If agent is running AND user typed text (or attached files), button switches from Stop to Send (Inject)!
    val hasDraft = inputText.isNotBlank() || attachments.isNotEmpty()
    val showStopButton = isAgentRunning && !hasDraft

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = 22.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Ensure at least 15% margin on left and right on tablets (configurable in settings)
        val isCompactPhone = maxWidth < 520.dp
        val sideFraction = if (isCompactPhone) 0.05f else settings.inputHorizontalMarginFraction.coerceIn(0.15f, 0.25f)
        val widthFraction = (1f - sideFraction * 2f).coerceIn(0.5f, 0.90f)

        Column(
            modifier = Modifier.fillMaxWidth(widthFraction),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Upward Popover Menus anchored directly above the floating input box
            AnimatedVisibility(
                visible = activeMenu != ActiveUpwardMenu.NONE,
                enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    when (activeMenu) {
                        ActiveUpwardMenu.ATTACH -> {
                            UpwardAttachMenu(
                                strings = strings,
                                onPickMedia = {
                                    activeMenu = ActiveUpwardMenu.NONE
                                    onPickMedia()
                                },
                                onPickFile = {
                                    activeMenu = ActiveUpwardMenu.NONE
                                    onPickFile()
                                },
                                onAddSource = {
                                    activeMenu = ActiveUpwardMenu.NONE
                                    onAddSourceClick()
                                },
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }

                        ActiveUpwardMenu.PERMISSION -> {
                            UpwardPermissionMenu(
                                strings = strings,
                                language = settings.language,
                                current = settings.permissionLevel,
                                onSelect = {
                                    onPermissionSelected(it)
                                    activeMenu = ActiveUpwardMenu.NONE
                                },
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }

                        ActiveUpwardMenu.MODEL_EFFORT -> {
                            UpwardModelEffortMenu(
                                strings = strings,
                                language = settings.language,
                                selectedModel = settings.selectedModel,
                                cachedModels = settings.cachedModels,
                                selectedEffort = settings.thinkingEffort,
                                isFetching = isFetchingModels,
                                error = modelsError,
                                filter = modelFilter,
                                onFilterChange = { modelFilter = it },
                                onRefresh = onRefreshModels,
                                onSelectModel = {
                                    onModelSelected(it)
                                    activeMenu = ActiveUpwardMenu.NONE
                                },
                                onSelectEffort = onEffortSelected,
                                modifier = Modifier.align(Alignment.BottomEnd)
                            )
                        }

                        ActiveUpwardMenu.NONE -> Unit
                    }
                }
            }

            // Main Floating Rounded Rectangle Input Box (flat monochrome, minimal/no stroke)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        spotColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Pending Attachment Chips
                if (attachments.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp)
                    ) {
                        attachments.forEach { att ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = when (att.type) {
                                        AttachmentType.IMAGE -> Icons.Rounded.Image
                                        AttachmentType.FILE -> Icons.Rounded.Description
                                        AttachmentType.SOURCE_URL -> Icons.Rounded.Link
                                        AttachmentType.SOURCE_WORKSPACE -> Icons.Rounded.FolderOpen
                                        AttachmentType.SOURCE_TOOL -> Icons.Rounded.Extension
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = att.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 160.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable { onRemoveAttachment(att.id) }
                                )
                            }
                        }
                    }
                }

                // Multi-line Input Area
                BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    maxLines = 6,
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = if (isAgentRunning) strings.injectPlaceholder else strings.inputPlaceholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                // Bottom Control Row:
                // Left: [+] + [Access Permission]
                // Right: [Model + Effort] + [Send/Stop]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Bottom-Left: Plus Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeMenu == ActiveUpwardMenu.ATTACH) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable {
                                activeMenu = if (activeMenu == ActiveUpwardMenu.ATTACH) ActiveUpwardMenu.NONE else ActiveUpwardMenu.ATTACH
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = strings.attachFile,
                            tint = if (activeMenu == ActiveUpwardMenu.ATTACH) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Right of Plus: Current Access Permission Pill
                    val permIcon = permissionIcon(settings.permissionLevel)
                    val permLabel = Localization.permissionName(settings.language, settings.permissionLevel)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (activeMenu == ActiveUpwardMenu.PERMISSION) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable {
                                activeMenu = if (activeMenu == ActiveUpwardMenu.PERMISSION) ActiveUpwardMenu.NONE else ActiveUpwardMenu.PERMISSION
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = permIcon,
                            contentDescription = null,
                            tint = if (activeMenu == ActiveUpwardMenu.PERMISSION) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = permLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeMenu == ActiveUpwardMenu.PERMISSION) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // Left of Send/Stop: Model + Thinking Effort Pill
                    val effortText = Localization.effortLabel(settings.language, settings.thinkingEffort)
                    val shortModel = settings.selectedModel.substringAfterLast('/').ifBlank { "Model" }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (activeMenu == ActiveUpwardMenu.MODEL_EFFORT) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable {
                                val opening = activeMenu != ActiveUpwardMenu.MODEL_EFFORT
                                activeMenu = if (opening) ActiveUpwardMenu.MODEL_EFFORT else ActiveUpwardMenu.NONE
                                if (opening) onRefreshModels()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (activeMenu == ActiveUpwardMenu.MODEL_EFFORT) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$shortModel · $effortText",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeMenu == ActiveUpwardMenu.MODEL_EFFORT) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = if (activeMenu == ActiveUpwardMenu.MODEL_EFFORT) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Spacer(Modifier.width(8.dp))

                    // Far Bottom-Right: Send / Stop / Inject Button
                    val btnEnabled = showStopButton || hasDraft
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (btnEnabled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable(enabled = btnEnabled) {
                                activeMenu = ActiveUpwardMenu.NONE
                                if (showStopButton) onStop() else onSendOrInject()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (showStopButton) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                            contentDescription = if (showStopButton) strings.stop else if (isAgentRunning) strings.inject else strings.send,
                            tint = if (btnEnabled) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpwardAttachMenu(
    strings: AppStrings,
    onPickMedia: () -> Unit,
    onPickFile: () -> Unit,
    onAddSource: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(230.dp)
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        UpwardMenuItem(icon = Icons.Rounded.Image, label = strings.attachMedia, onClick = onPickMedia)
        UpwardMenuItem(icon = Icons.Rounded.AttachFile, label = strings.attachFile, onClick = onPickFile)
        UpwardMenuItem(icon = Icons.Rounded.AddLink, label = strings.addSource, onClick = onAddSource)
    }
}

@Composable
private fun UpwardPermissionMenu(
    strings: AppStrings,
    language: AppLanguage,
    current: PermissionLevel,
    onSelect: (PermissionLevel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 280.dp, max = 360.dp)
            .shadow(10.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = strings.accessPermission,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
        PermissionLevel.entries.forEach { level ->
            val selected = level == current
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { onSelect(level) }
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Icon(
                    imageVector = permissionIcon(level),
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Localization.permissionName(language, level),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Localization.permissionDesc(language, level),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UpwardModelEffortMenu(
    strings: AppStrings,
    language: AppLanguage,
    selectedModel: String,
    cachedModels: List<String>,
    selectedEffort: ThinkingEffort,
    isFetching: Boolean,
    error: String?,
    filter: String,
    onFilterChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectModel: (String) -> Unit,
    onSelectEffort: (ThinkingEffort) -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredModels = remember(cachedModels, filter) {
        if (filter.isBlank()) cachedModels
        else cachedModels.filter { it.contains(filter, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .widthIn(min = 320.dp, max = 420.dp)
            .shadow(10.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp)
    ) {
        // Thinking Effort Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Psychology,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.thinkingEffort,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ThinkingEffort.entries.forEach { eff ->
                val active = eff == selectedEffort
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                        .clickable { onSelectEffort(eff) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = Localization.effortLabel(language, eff),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search & Refresh Models Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                BasicTextField(
                    value = filter,
                    onValueChange = onFilterChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                    decorationBox = { inner ->
                        if (filter.isEmpty()) {
                            Text(
                                text = strings.searchModels,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .clickable(enabled = !isFetching, onClick = onRefresh),
                contentAlignment = Alignment.Center
            ) {
                if (isFetching) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = strings.refreshModels,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(8.dp))

        // Scrollable Model List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filteredModels.isEmpty()) {
                item {
                    Text(
                        text = if (isFetching) strings.fetchingModels else strings.noModelsFound,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                items(filteredModels) { modelId ->
                    val active = modelId == selectedModel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable { onSelectModel(modelId) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = modelId,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpwardMenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

fun permissionIcon(level: PermissionLevel): ImageVector = when (level) {
    PermissionLevel.ALWAYS_REVIEW -> Icons.Rounded.VerifiedUser
    PermissionLevel.AUTO_REVIEW -> Icons.Rounded.Shield
    PermissionLevel.WORKSPACE_FULL -> Icons.Rounded.FolderSpecial
    PermissionLevel.FULL_ACCESS -> Icons.Rounded.AdminPanelSettings
}
