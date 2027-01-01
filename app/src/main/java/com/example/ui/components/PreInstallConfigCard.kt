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
                        // Module 06 cluster & vehicle preset selector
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }

                    // Dynamic Package Config Files Editor (scoped to selected modules)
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
                            val fileOverrides = config.configOverrides[file.relativePath].orEmpty()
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
                    }
                }
            }
        }
    }
}
