package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PackageConfigScanner
import com.example.domain.AppStrings
import com.example.domain.ClusterTypeChoice
import com.example.domain.ConfigEntry
import com.example.domain.EditableConfigFile
import com.example.domain.LocalAppStrings
import com.example.domain.PreInstallConfig
import com.example.domain.matchesSelectedPrefixes
import com.example.domain.overrideCountForFiles
import com.example.ui.theme.JetBrainsMonoFamily

fun ClusterTypeChoice.displayLabel(s: AppStrings): String = when (this) {
    ClusterTypeChoice.ASK_DURING_INSTALL -> s.preInstallClusterAsk
    ClusterTypeChoice.KEEP_EXISTING -> s.preInstallClusterKeep
    ClusterTypeChoice.CIROCCO -> s.preInstallClusterCirocco
    ClusterTypeChoice.VISTEON -> s.preInstallClusterVisteon
}

private fun resolveEntryHint(entry: ConfigEntry, s: AppStrings): String {
    if (entry.comment.isNotBlank()) return entry.comment
    val upperKey = entry.key.uppercase()
    return when {
        upperKey == "PICTURE" -> s.preInstallHintPicture
        upperKey == "CROP_FULL_ROUTE" || upperKey == "CROP_WINDOW_ROUTE" -> s.preInstallHintCropRoute
        upperKey.startsWith("CROP_") -> s.preInstallHintCrop
        upperKey.startsWith("SIZE_") -> s.preInstallHintSize
        upperKey == "MENU" -> s.preInstallHintMenu
        upperKey == "VIEW" -> s.preInstallHintView
        upperKey == "CONTRAST" -> s.preInstallHintContrast
        upperKey == "TWO_CAMERAS" -> s.preInstallHintTwoCameras
        upperKey == "CAR_KEY" -> s.preInstallHintCarKey
        upperKey == "COVER_NO_LEAK" -> s.preInstallHintCoverNoLeak
        else -> ""
    }
}

/**
 * Compact inline config panel rendered directly underneath a selected module card on InstallScreen.
 */
@Composable
fun InlineModuleConfigPanel(
    modulePrefix: String,
    moduleFiles: List<EditableConfigFile>,
    config: PreInstallConfig,
    isModule06Installed: Boolean,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetModuleOverrides: () -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val isMod06 = modulePrefix == "06"
    if (!isMod06 && moduleFiles.isEmpty()) return

    var expanded by rememberSaveable(modulePrefix, initiallyExpanded) {
        mutableStateOf(initiallyExpanded)
    }

    val totalEntries = moduleFiles.sumOf { it.entries.size }
    val overrideCount = config.overrideCountForFiles(moduleFiles)
    val headerTitle = if (isMod06) {
        s.preInstallModulePresetAndConfigsTitle
    } else {
        s.preInstallModuleConfigsTitleFmt.format(totalEntries)
    }
    val previewKeys = moduleFiles.flatMap { it.entries }.map { it.key }.take(4)
    val headerSubtitle = buildString {
        if (isMod06) {
            append(config.clusterType.displayLabel(s))
            if (previewKeys.isNotEmpty()) append(" • ")
        }
        if (previewKeys.isNotEmpty()) {
            append(previewKeys.joinToString(", "))
            if (totalEntries > previewKeys.size) append("…")
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("inline_module_config_$modulePrefix"),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
        Surface(
            onClick = { expanded = !expanded },
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("inline_module_config_toggle_$modulePrefix"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (headerSubtitle.isNotBlank()) {
                        Text(
                            text = headerSubtitle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (!isMod06) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (overrideCount > 0) {
                    StatusPill(
                        text = s.preInstallOverridesCountFmt.format(overrideCount),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = headerTitle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (isMod06) {
                        Module06ClusterConfigSection(
                            config = config,
                            isModule06Installed = isModule06Installed,
                            onSelectClusterType = onSelectClusterType,
                            onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                        )
                        if (moduleFiles.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }

                    if (moduleFiles.isNotEmpty()) {
                        if (overrideCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = onResetModuleOverrides,
                                    modifier = Modifier.testTag("inline_module_reset_$modulePrefix"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(s.preInstallResetConfigs)
                                }
                            }
                        }

                        moduleFiles.forEach { file ->
                            ConfigFileEntriesSection(
                                file = file,
                                fileOverrides = config.configOverrides[file.relativePath].orEmpty(),
                                onUpdateConfigOverride = onUpdateConfigOverride,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Separate card for module-independent (global/root) config files when present in the verified package.
 */
@Composable
fun GlobalPreInstallConfigCard(
    globalFiles: List<EditableConfigFile>,
    config: PreInstallConfig,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetGlobalOverrides: () -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (globalFiles.isEmpty()) return
    val s = LocalAppStrings.current
    var expanded by rememberSaveable(initiallyExpanded) { mutableStateOf(initiallyExpanded) }
    val overrideCount = config.overrideCountForFiles(globalFiles)
    val totalEntries = globalFiles.sumOf { it.entries.size }

    CockpitCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_preinstall_config_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("global_preinstall_config_toggle"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = s.preInstallGlobalConfigsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = s.preInstallModuleConfigsTitleFmt.format(totalEntries),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (overrideCount > 0) {
                        StatusPill(
                            text = s.preInstallOverridesCountFmt.format(overrideCount),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = s.preInstallGlobalConfigsTitle,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (overrideCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = onResetGlobalOverrides,
                                modifier = Modifier.testTag("global_preinstall_reset_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(s.preInstallResetConfigs)
                            }
                        }
                    }
                    globalFiles.forEach { file ->
                        ConfigFileEntriesSection(
                            file = file,
                            fileOverrides = config.configOverrides[file.relativePath].orEmpty(),
                            onUpdateConfigOverride = onUpdateConfigOverride,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Combined config card retained for the confirmation dialog's ModuleConfigBottomSheet.
 */
@Composable
fun PreInstallConfigCard(
    config: PreInstallConfig,
    editableConfigFiles: List<EditableConfigFile>,
    selectedModulePrefixes: Set<String>,
    isModule06Installed: Boolean,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetConfigOverrides: () -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    var expanded by rememberSaveable(initiallyExpanded) { mutableStateOf(initiallyExpanded) }

    val showModule06Section = "06" in selectedModulePrefixes
    val visibleFiles = editableConfigFiles.filter { it.matchesSelectedPrefixes(selectedModulePrefixes) }
    val visibleOverrideCount = config.overrideCountForFiles(visibleFiles)

    val clusterLabel = config.clusterType.displayLabel(s)
    val summaryText = if (showModule06Section) {
        s.preInstallSummaryFmt.format(clusterLabel, visibleOverrideCount)
    } else {
        s.preInstallSelectedSummaryFmt.format(selectedModulePrefixes.size, visibleOverrideCount)
    }

    CockpitCard(
        modifier = modifier.testTag("preinstall_config_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("preinstall_config_toggle"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = s.preInstallTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = summaryText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (visibleOverrideCount > 0) {
                        StatusPill(
                            text = s.preInstallOverridesCountFmt.format(visibleOverrideCount),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = s.preInstallTitle,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Text(
                        text = s.preInstallSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (showModule06Section) {
                        Module06ClusterConfigSection(
                            config = config,
                            isModule06Installed = isModule06Installed,
                            onSelectClusterType = onSelectClusterType,
                            onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = s.preInstallPackageConfigsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (visibleOverrideCount > 0) {
                            TextButton(
                                onClick = onResetConfigOverrides,
                                modifier = Modifier.testTag("preinstall_reset_configs_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(s.preInstallResetConfigs)
                            }
                        }
                    }

                    if (visibleFiles.isEmpty()) {
                        Text(
                            text = if (editableConfigFiles.isNotEmpty() || !showModule06Section) {
                                s.preInstallNoSelectedConfigsNote
                            } else {
                                s.preInstallNoConfigsNote
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        visibleFiles.forEach { file ->
                            ConfigFileEntriesSection(
                                file = file,
                                fileOverrides = config.configOverrides[file.relativePath].orEmpty(),
                                onUpdateConfigOverride = onUpdateConfigOverride,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Module06ClusterConfigSection(
    config: PreInstallConfig,
    isModule06Installed: Boolean,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
) {
    val s = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = s.preInstallClusterLabel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val choices = listOf(
            ClusterTypeChoice.ASK_DURING_INSTALL to "preinstall_cluster_ask",
            ClusterTypeChoice.KEEP_EXISTING to "preinstall_cluster_keep",
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(choices, key = { it.first.code }) { (choice, tag) ->
                FilterChip(
                    selected = config.clusterType == choice,
                    onClick = { onSelectClusterType(choice) },
                    label = {
                        Text(
                            text = choice.displayLabel(s),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag(tag),
                )
            }
        }

        Text(
            text = s.preInstallVehiclePresetsNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (isModule06Installed && config.clusterType != ClusterTypeChoice.KEEP_EXISTING) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = s.preInstallClusterHintInstalled,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    TextButton(
                        onClick = { onSelectClusterType(ClusterTypeChoice.KEEP_EXISTING) },
                        modifier = Modifier.testTag("preinstall_cluster_apply_keep_hint"),
                    ) {
                        Text(s.preInstallClusterKeep)
                    }
                }
            }
        }

        val canAutoAnswer = config.clusterType != ClusterTypeChoice.ASK_DURING_INSTALL
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = s.preInstallAutoAnswerLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (canAutoAnswer) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = s.preInstallAutoAnswerSub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = canAutoAnswer && config.autoAnswerClusterPrompt,
                onCheckedChange = onToggleAutoAnswerCluster,
                enabled = canAutoAnswer,
                modifier = Modifier.testTag("preinstall_auto_answer_switch"),
            )
        }
    }
}

@Composable
fun ConfigFileEntriesSection(
    file: EditableConfigFile,
    fileOverrides: Map<String, String>,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = file.relativePath,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        file.entries.forEach { entry ->
            val currentValue = fileOverrides[entry.key] ?: entry.defaultValue
            val isModified = currentValue != entry.defaultValue
            val defaultDisplay = entry.defaultValue.ifBlank { s.preInstallEmptyValue }
            val defaultLine = s.preInstallDefaultValueFmt.format(defaultDisplay)
            val hint = resolveEntryHint(entry, s)

            if (entry.kind.isBoolean) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = entry.key,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = if (isModified) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isModified) {
                                StatusPill(
                                    text = s.preInstallModifiedBadge,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                        Text(
                            text = defaultLine,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (hint.isNotBlank()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Switch(
                        checked = PackageConfigScanner.isChecked(currentValue),
                        onCheckedChange = { checked ->
                            val next = PackageConfigScanner.formatBooleanValue(entry.kind, checked)
                            onUpdateConfigOverride(
                                file.relativePath,
                                entry.key,
                                next,
                                entry.defaultValue,
                            )
                        },
                        modifier = Modifier.testTag("preinstall_entry_${file.relativePath}_${entry.key}"),
                    )
                }
            } else {
                OutlinedTextField(
                    value = currentValue,
                    onValueChange = { next ->
                        onUpdateConfigOverride(
                            file.relativePath,
                            entry.key,
                            next,
                            entry.defaultValue,
                        )
                    },
                    label = {
                        Text(
                            text = entry.key,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (isModified) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    placeholder = {
                        Text(
                            text = defaultDisplay,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        )
                    },
                    supportingText = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = defaultLine,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (isModified) {
                                    StatusPill(
                                        text = s.preInstallModifiedBadge,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            if (hint.isNotBlank()) {
                                Text(
                                    text = hint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preinstall_entry_${file.relativePath}_${entry.key}"),
                )
            }
        }
    }
}
