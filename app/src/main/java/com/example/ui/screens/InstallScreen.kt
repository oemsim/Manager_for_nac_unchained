package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ClusterTypeChoice
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleCategory
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacModule
import com.example.domain.SshConnectionState
import com.example.domain.UpdateAdvisory
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CollapsibleConsoleCard
import com.example.ui.components.GlobalPreInstallConfigCard
import com.example.ui.components.InlineModuleConfigPanel
import com.example.ui.components.InstallFinalConfirmDialog
import com.example.ui.components.InstallStep1ConfirmDialog
import com.example.ui.components.InteractiveTerminalInputBar
import com.example.ui.components.ModuleConfigBottomSheet
import com.example.ui.components.NacNoticesCard
import com.example.ui.components.StatusPill
import com.example.ui.components.Wave4WarningBanner
import com.example.ui.components.formatFileSize
import com.example.ui.components.targetModuleIdsFor
import com.example.ui.components.targetPrefixesFor
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallScreen(
    state: NacUiState,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ModuleCategory?) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectRecommended: () -> Unit,
    onClearSelection: () -> Unit,
    onInspectModule: (String?) -> Unit,
    onDownloadPackage: () -> Unit,
    onVerifyPackage: () -> Unit,
    onExportUsb: () -> Unit,
    onDeploySelected: () -> Unit,
    onIncludeInstalledModules: () -> Unit,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetConfigOverrides: () -> Unit,
    onResetConfigOverridesForFiles: (Set<String>) -> Unit = {},
    onConsumeDeployConfirmRequest: () -> Unit,
    onClearLogs: () -> Unit,
    onClearNotices: () -> Unit,
    onSendInteractiveReply: (String) -> Unit,
    onAbortScript: () -> Unit,
    onNavigateUnit: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val pkg = state.localPackage
    val isOutdated = pkg != null && !pkg.matchesVerifiedBaseline
    val isVerified = pkg != null && pkg.isReadyForVerifiedDeploy
    val hasUpstreamNotice = state.snapshot?.advisory == UpdateAdvisory.UPSTREAM_HAS_CHANGES
    val isConnected = state.sshState == SshConnectionState.CONNECTED
    val filtered = state.filteredModules
    val inspected = state.inspectedModule
    val configsByPrefix = remember(state.editableConfigFiles) {
        state.editableConfigFiles.groupBy { it.modulePrefix }
    }
    val globalConfigFiles = remember(configsByPrefix) {
        configsByPrefix[""].orEmpty()
    }

    var showDeployConfirm by remember { mutableStateOf(false) }
    var showFinalDeployConfirm by remember { mutableStateOf(false) }
    var showModuleConfigSheet by remember { mutableStateOf(false) }
    var confirmWave4 by remember { mutableStateOf(false) }
    var confirmParked by remember { mutableStateOf(false) }
    var confirmLicenseRisk by remember { mutableStateOf(false) }

    val targetModuleIds = remember(state.selectedModuleIds, state.modules) {
        targetModuleIdsFor(state)
    }
    val targetPrefixes = remember(targetModuleIds) {
        targetPrefixesFor(targetModuleIds)
    }
    val isModule06Installed = remember(state.deviceInfo.installedComponents, state.modules) {
        state.deviceInfo.installedComponents.any { it.id.startsWith("06_") || it.id == "06" } ||
            state.modules.any {
                it.numberPrefix == "06" && (
                    it.installStatus == ModuleInstallStatus.INSTALLED ||
                        it.installStatus == ModuleInstallStatus.DISABLED
                    )
            }
    }

    LaunchedEffect(state.requestOpenDeployConfirm) {
        if (state.requestOpenDeployConfirm) {
            confirmWave4 = false
            confirmParked = false
            confirmLicenseRisk = false
            showDeployConfirm = true
            onConsumeDeployConfirmRequest()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Local Package Card (Download / Verify / USB)
            item {
                CockpitCard(
                    borderColor = when {
                        pkg != null && !isVerified -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        isVerified -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    },
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = when {
                                        isVerified -> MaterialTheme.colorScheme.tertiary
                                        pkg != null -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = s.installPackageSectionTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            StatusPill(
                                text = when {
                                    isVerified -> pkg.branch.ifBlank { VerifiedBaseline.VERIFIED_RELEASE_TAG }
                                    isOutdated -> pkg.branch.ifBlank { s.statusError }
                                    pkg != null -> s.statusError
                                    else -> s.labelMissing
                                },
                                containerColor = when {
                                    isVerified -> MaterialTheme.colorScheme.tertiaryContainer
                                    isOutdated || pkg != null -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = when {
                                    isVerified -> MaterialTheme.colorScheme.onTertiaryContainer
                                    isOutdated || pkg != null -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }

                        Text(
                            text = when {
                                pkg == null -> "${s.pkgNotDownloaded} (${VerifiedBaseline.VERIFIED_RELEASE_TAG})"
                                isOutdated -> s.pkgOutdatedPromptFmt.format(
                                    pkg.branch.ifBlank { "?" },
                                    VerifiedBaseline.VERIFIED_RELEASE_TAG,
                                )
                                !isVerified -> s.pkgFailedLocked
                                else -> "${pkg.fileCount} files • ${formatFileSize(pkg.sizeBytes)} • MD5 ${pkg.archiveMd5.take(8)}…"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pkg != null && !isVerified) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )

                        if (hasUpstreamNotice) {
                            Text(
                                text = s.upstreamInfoOnlyNoteFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        if (state.downloadProgress.isActive) {
                            LinearProgressIndicator(
                                progress = { state.downloadProgress.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Text(
                                text = state.downloadProgress.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onDownloadPackage,
                                enabled = !state.downloadProgress.isActive,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("download_package_button"),
                            ) {
                                Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isOutdated) {
                                        s.btnDownloadVerifiedFmt.format(VerifiedBaseline.VERIFIED_RELEASE_TAG)
                                    } else {
                                        s.btnDownloadBase
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            FilledTonalButton(
                                onClick = onVerifyPackage,
                                enabled = pkg != null && !state.downloadProgress.isActive,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("verify_local_package_button"),
                            ) {
                                Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.btnVerify, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onExportUsb,
                                enabled = isVerified,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("deploy_export_usb_button"),
                            ) {
                                Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(s.btnUsb, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 2. Connection hint if offline
            if (!isConnected) {
                item {
                    CockpitCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lan,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = s.statusDisconnected,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            TextButton(
                                onClick = onNavigateUnit,
                                modifier = Modifier.testTag("install_go_unit_button"),
                            ) {
                                Text(s.btnGoToUnitConnect)
                            }
                        }
                    }
                }
            }

            // Missing installed modules warning (v1.6+ no-mix rule)
            if (state.missingInstalledFromSelection.isNotEmpty()) {
                item {
                    Wave4WarningBanner(
                        title = s.v16NoMixTitle,
                        body = s.v16NoMixBody,
                        isCritical = true,
                    )
                }
                item {
                    FilledTonalButton(
                        onClick = onIncludeInstalledModules,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("include_installed_modules_button"),
                    ) {
                        Text(
                            text = s.btnIncludeInstalledFmt.format(
                                state.missingInstalledFromSelection.size,
                                state.missingInstalledFromSelection.joinToString(", ") { it.take(2) },
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 3. Search & Category Filters
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(s.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = s.btnClear)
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

            // 4. Module Catalog (01-10) with inline per-module fine-grained config directly underneath
            items(filtered, key = { it.id }) { mod ->
                val modFiles = configsByPrefix[mod.numberPrefix].orEmpty()
                InstallModuleCard(
                    module = mod,
                    inlineConfigContent = {
                        AnimatedVisibility(
                            visible = mod.selectedForAction && (modFiles.isNotEmpty() || mod.numberPrefix == "06"),
                        ) {
                            InlineModuleConfigPanel(
                                modulePrefix = mod.numberPrefix,
                                moduleFiles = modFiles,
                                config = state.preInstallConfig,
                                isModule06Installed = isModule06Installed,
                                onSelectClusterType = onSelectClusterType,
                                onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                                onUpdateConfigOverride = onUpdateConfigOverride,
                                onResetModuleOverrides = {
                                    onResetConfigOverridesForFiles(modFiles.map { it.relativePath }.toSet())
                                },
                            )
                        }
                    },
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
                            Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                            Text(s.emptyModulesTitle, style = MaterialTheme.typography.titleMedium)
                            Text(s.emptyModulesBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // 5. Module-independent (global/root) config card — shown separately only when present
            if (globalConfigFiles.isNotEmpty()) {
                item {
                    GlobalPreInstallConfigCard(
                        globalFiles = globalConfigFiles,
                        config = state.preInstallConfig,
                        onUpdateConfigOverride = onUpdateConfigOverride,
                        onResetGlobalOverrides = {
                            onResetConfigOverridesForFiles(globalConfigFiles.map { it.relativePath }.toSet())
                        },
                    )
                }
            }

            // Remote verification summary if present
            state.remoteVerificationReport?.let { vr ->
                item {
                    CockpitCard(
                        containerColor = if (vr.passed) {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                        },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (vr.passed) s.remoteVerifyPassedFmt.format(vr.matchedCount, vr.totalChecked) else s.remoteVerifyFailed,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (vr.passed) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            )
                            if (vr.usedFallbackWarning != null) {
                                Text(vr.usedFallbackWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            if (!vr.passed) {
                                Text(
                                    text = s.verifyMismatchSummaryFmt.format(vr.missingFiles.size, vr.sizeMismatches.size, vr.md5Mismatches.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            if (state.deployProgress.isActive) {
                item {
                    CockpitCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { state.deployProgress.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Text(
                                text = state.deployProgress.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            if (state.nacNotices.isNotEmpty()) {
                item {
                    NacNoticesCard(notices = state.nacNotices, onClear = onClearNotices)
                }
            }

            item {
                CollapsibleConsoleCard(
                    lines = state.terminalLogs,
                    emptyText = s.emptyLogsBody,
                    isActive = state.isScriptRunning || state.deployProgress.isActive,
                    onCopyLogs = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("NAC SSH Logs", state.terminalLogs.joinToString("\n")))
                    },
                    onClearLogs = onClearLogs,
                )
            }

            if (state.isScriptRunning && state.pendingPrompt == null) {
                item {
                    InteractiveTerminalInputBar(
                        onSendReply = onSendInteractiveReply,
                        onAbort = onAbortScript,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // Sticky bottom deploy bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Button(
                        onClick = {
                            if (isConnected) {
                                confirmWave4 = false
                                confirmParked = false
                                confirmLicenseRisk = false
                                showDeployConfirm = true
                            } else {
                                onNavigateUnit()
                            }
                        },
                        enabled = (!isConnected || (isVerified && !state.deployProgress.isActive && state.deviceInfo.waveWarning == null)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("deploy_to_car_button"),
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Rounded.RocketLaunch else Icons.Rounded.Lan,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isConnected) {
                                s.btnInstallToCarFmt.format(targetModuleIds.size)
                            } else {
                                s.btnGoToUnitConnect
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
            InstallModuleDetailSheet(
                module = inspected,
                onToggleSelect = { onToggleSelect(inspected.id) },
                onOpenUrl = { onOpenUrl(inspected.htmlUrl) },
                onClose = { onInspectModule(null) },
            )
        }
    }

    if (showDeployConfirm) {
        InstallStep1ConfirmDialog(
            state = state,
            targetCount = targetModuleIds.size,
            targetPrefixes = targetPrefixes,
            confirmWave4 = confirmWave4,
            confirmParked = confirmParked,
            confirmLicenseRisk = confirmLicenseRisk,
            onConfirmWave4Change = { confirmWave4 = it },
            onConfirmParkedChange = { confirmParked = it },
            onConfirmLicenseRiskChange = { confirmLicenseRisk = it },
            onIncludeInstalledModules = onIncludeInstalledModules,
            onOpenConfigureModules = {
                showDeployConfirm = false
                showModuleConfigSheet = true
            },
            onContinue = {
                showDeployConfirm = false
                showFinalDeployConfirm = true
            },
            onDismiss = { showDeployConfirm = false },
        )
    }

    if (showFinalDeployConfirm) {
        InstallFinalConfirmDialog(
            state = state,
            isConnected = isConnected,
            targetModuleIds = targetModuleIds,
            onIncludeInstalledModules = onIncludeInstalledModules,
            onOpenConfigureModules = {
                showFinalDeployConfirm = false
                showModuleConfigSheet = true
            },
            onConfirmInstall = {
                showFinalDeployConfirm = false
                onDeploySelected()
            },
            onDismiss = { showFinalDeployConfirm = false },
        )
    }

    if (showModuleConfigSheet) {
        ModuleConfigBottomSheet(
            state = state,
            targetPrefixes = targetPrefixes,
            onSelectClusterType = onSelectClusterType,
            onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
            onUpdateConfigOverride = onUpdateConfigOverride,
            onResetConfigOverrides = onResetConfigOverrides,
            onDismiss = { showModuleConfigSheet = false },
        )
    }
}

@Composable
private fun InstallModuleCard(
    module: NacModule,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    inlineConfigContent: (@Composable () -> Unit)? = null,
) {
    val s = LocalAppStrings.current
    val borderColor = when {
        module.selectedForAction -> MaterialTheme.colorScheme.primary
        module.installStatus == ModuleInstallStatus.INSTALLED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
    }
    CockpitCard(
        onClick = onClick,
        borderColor = borderColor,
        containerColor = if (module.selectedForAction) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("module_card_${module.numberPrefix}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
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
                        imageVector = if (module.selectedForAction) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                        contentDescription = module.displayName,
                        tint = if (module.selectedForAction) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = module.numberPrefix,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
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
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                ModuleInstallStatus.UNKNOWN -> Unit
                            }
                            if (module.isDeprecated) {
                                StatusPill(s.pillDeprecated, MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                            }
                            if (module.isNewInRepo) {
                                StatusPill(s.pillNew, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }
            inlineConfigContent?.invoke()
        }
    }
}

@Composable
private fun InstallModuleDetailSheet(
    module: NacModule,
    onToggleSelect: () -> Unit,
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
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = module.numberPrefix,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(module.displayName, style = MaterialTheme.typography.headlineSmall)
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
        )
        CockpitCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("${s.labelCategory}: ${s.categoryLabel(module.category)}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "${s.labelDeviceDir}: /opt/nac-unchained/features/${module.id}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onToggleSelect,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text(if (module.selectedForAction) s.btnRemoveFromList else s.btnAddToList, maxLines = 1)
            }
            OutlinedButton(
                onClick = onOpenUrl,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "GitHub", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(s.btnSource)
            }
        }
        TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) {
            Text(s.actionClose)
        }
    }
}
