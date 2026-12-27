package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleCategory
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacModule
import com.example.domain.SshConnectionState
import com.example.ui.NacUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModulesScreen(
    state: NacUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ModuleCategory?) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectRecommended: () -> Unit,
    onClearSelection: () -> Unit,
    onInspectModule: (String?) -> Unit,
    onToggleDisabled: (String, Boolean) -> Unit,
    onUninstallModule: (String) -> Unit,
    onRunCheckClean: (String) -> Unit,
    onDeploySelected: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val filtered = state.filteredModules
    val inspected = state.inspectedModule

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(s.searchPlaceholder) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = s.btnClear)
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modules_search_input"),
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedCategory == null,
                            onClick = { onSelectCategory(null) },
                            label = { Text("${s.filterAll} (${state.modules.size})") },
                            modifier = Modifier.testTag("filter_all"),
                        )
                    }
                    items(ModuleCategory.entries.filter { cat -> state.modules.any { it.category == cat } }) { cat ->
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = {
                                onSelectCategory(if (state.selectedCategory == cat) null else cat)
                            },
                            label = { Text(s.categoryLabel(cat)) },
                            modifier = Modifier.testTag("filter_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = s.selectedCountFmt.format(state.selectedModuleIds.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = onSelectRecommended,
                            modifier = Modifier.testTag("select_recommended_button"),
                        ) {
                            Icon(Icons.Rounded.SelectAll, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnRecommended)
                        }
                        if (state.selectedModuleIds.isNotEmpty()) {
                            TextButton(
                                onClick = onClearSelection,
                                modifier = Modifier.testTag("clear_selection_button"),
                            ) {
                                Text(s.btnClear)
                            }
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { mod ->
                ModuleCard(
                    module = mod,
                    onToggleSelect = { onToggleSelect(mod.id) },
                    onClick = { onInspectModule(mod.id) },
                )
            }

            if (filtered.isEmpty()) {
                item {
                    CockpitCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = s.emptyModulesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.emptyModulesBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Sticky bottom action bar when modules are selected
        if (state.selectedModuleIds.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Button(
                    onClick = onDeploySelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("deploy_selected_from_catalog_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.sshState == SshConnectionState.CONNECTED) {
                            s.btnDeploySelectedFmt.format(state.selectedModuleIds.size)
                        } else {
                            s.btnPrepareSelectedFmt.format(state.selectedModuleIds.size)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (inspected != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onInspectModule(null) },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ModuleDetailSheetContent(
                module = inspected,
                isConnected = state.sshState == SshConnectionState.CONNECTED,
                onToggleSelect = { onToggleSelect(inspected.id) },
                onToggleDisabled = {
                    onToggleDisabled(inspected.id, inspected.installStatus == ModuleInstallStatus.DISABLED)
                },
                onUninstall = {
                    onUninstallModule(inspected.id)
                    onInspectModule(null)
                },
                onRunCheckClean = { onRunCheckClean(inspected.id) },
                onOpenUrl = { onOpenUrl(inspected.htmlUrl) },
                onClose = { onInspectModule(null) },
            )
        }
    }
}

@Composable
private fun ModuleCard(
    module: NacModule,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
) {
    val s = LocalAppStrings.current
    val borderColor = when {
        module.selectedForAction -> MaterialTheme.colorScheme.primary
        module.installStatus == ModuleInstallStatus.INSTALLED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    CockpitCard(
        onClick = onClick,
        borderColor = borderColor,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module_card_${module.numberPrefix}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            IconButton(
                onClick = onToggleSelect,
                modifier = Modifier.testTag("module_select_${module.numberPrefix}"),
            ) {
                Icon(
                    imageVector = if (module.selectedForAction) {
                        Icons.Rounded.CheckBox
                    } else {
                        Icons.Rounded.CheckBoxOutlineBlank
                    },
                    contentDescription = module.displayName,
                    tint = if (module.selectedForAction) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = module.numberPrefix,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Text(
                        text = module.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = s.moduleDescription(module.id, module.description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val hasStatusPill = module.installStatus != ModuleInstallStatus.UNKNOWN ||
                    module.isDeprecated ||
                    module.isNewInRepo
                if (hasStatusPill) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (module.installStatus) {
                            ModuleInstallStatus.INSTALLED -> StatusPill(
                                text = s.pillInstalled,
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                leadingDot = true,
                            )
                            ModuleInstallStatus.DISABLED -> StatusPill(
                                text = s.pillDisabled,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                leadingDot = true,
                            )
                            ModuleInstallStatus.NOT_INSTALLED -> StatusPill(
                                text = s.pillNotInstalled,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ModuleInstallStatus.UNKNOWN -> Unit
                        }

                        if (module.isDeprecated) {
                            StatusPill(
                                text = s.pillDeprecated,
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        if (module.isNewInRepo) {
                            StatusPill(
                                text = s.pillNew,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModuleDetailSheetContent(
    module: NacModule,
    isConnected: Boolean,
    onToggleSelect: () -> Unit,
    onToggleDisabled: () -> Unit,
    onUninstall: () -> Unit,
    onRunCheckClean: () -> Unit,
    onOpenUrl: () -> Unit,
    onClose: () -> Unit,
) {
    val s = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = module.numberPrefix,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = module.displayName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = module.id,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = s.moduleDescription(module.id, module.description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        CockpitCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${s.labelCategory}: ${s.categoryLabel(module.category)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${s.labelDeviceDir}: /opt/nac-unchained/features/${module.id}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (module.sha.isNotBlank()) {
                    Text(
                        text = "GitHub SHA: ${module.sha.take(12)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onToggleSelect,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (module.selectedForAction) s.btnRemoveFromList else s.btnAddToList, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onOpenUrl,
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "GitHub", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.btnSource)
            }
        }

        if (isConnected) {
            if (module.installStatus == ModuleInstallStatus.INSTALLED || module.installStatus == ModuleInstallStatus.DISABLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilledTonalButton(
                        onClick = onToggleDisabled,
                        modifier = Modifier.weight(1f),
                    ) {
                        val isDis = module.installStatus == ModuleInstallStatus.DISABLED
                        Icon(
                            if (isDis) Icons.Rounded.PlayCircleOutline else Icons.Rounded.PauseCircleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isDis) s.btnEnable else s.btnPause)
                    }
                    OutlinedButton(
                        onClick = onUninstall,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(s.btnUninstall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            if (module.hasCheckCleanScript) {
                OutlinedButton(
                    onClick = onRunCheckClean,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.btnCheckClean)
                }
            }
        }

        TextButton(
            onClick = onClose,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(s.actionClose)
        }
    }
}
