package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleInstallStatus
import com.example.domain.SshConnectionState
import com.example.ui.NacUiState
import com.example.ui.components.CockpitCard
import com.example.ui.components.CollapsibleConsoleCard
import com.example.ui.components.InteractiveTerminalInputBar
import com.example.ui.components.NacNoticesCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UninstallAllConfirmDialog
import com.example.ui.components.Wave4WarningBanner

private data class UninstallRowModel(
    val id: String,
    val prefix: String,
    val title: String,
    val status: ModuleInstallStatus,
    val hasBackup: Boolean,
    val hasCheckClean: Boolean,
    val isLegacy: Boolean,
    val isInstalledOnUnit: Boolean,
)

@Composable
fun UninstallScreen(
    state: NacUiState,
    onToggleDisabled: (String, Boolean) -> Unit,
    onUninstallModule: (String) -> Unit,
    onRunCheckClean: (String) -> Unit,
    onRunAllCheckClean: () -> Unit,
    onRunFeatureStatus: () -> Unit,
    onUninstallAll: () -> Unit,
    onNavigateUnit: () -> Unit,
    onClearLogs: () -> Unit,
    onClearNotices: () -> Unit,
    onSendInteractiveReply: (String) -> Unit,
    onAbortScript: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isConnected = state.sshState == SshConnectionState.CONNECTED
    val isBusy = state.deployProgress.isActive || state.isScriptRunning
    var showUninstallAllConfirm by remember { mutableStateOf(false) }

    val knownModulesById = remember(state.modules) { state.modules.associateBy { it.id } }

    // Show installed & legacy modules when connected with scan results; otherwise show full 01-10 preview!
    val rows = remember(state.deviceInfo.installedComponents, state.modules, isConnected) {
        if (isConnected && state.deviceInfo.installedComponents.isNotEmpty()) {
            state.deviceInfo.installedComponents.map { comp ->
                val catalog = knownModulesById[comp.id]
                UninstallRowModel(
                    id = comp.id,
                    prefix = catalog?.numberPrefix ?: comp.id.take(2),
                    title = catalog?.displayName ?: comp.id,
                    status = comp.status,
                    hasBackup = comp.hasBackup,
                    hasCheckClean = comp.hasCheckCleanScript || (catalog?.hasCheckCleanScript == true),
                    isLegacy = catalog == null,
                    isInstalledOnUnit = true,
                )
            }
        } else {
            state.modules.map { mod ->
                UninstallRowModel(
                    id = mod.id,
                    prefix = mod.numberPrefix,
                    title = mod.displayName,
                    status = mod.installStatus,
                    hasBackup = false,
                    hasCheckClean = mod.hasCheckCleanScript,
                    isLegacy = false,
                    isInstalledOnUnit = mod.installStatus == ModuleInstallStatus.INSTALLED ||
                        mod.installStatus == ModuleInstallStatus.DISABLED,
                )
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Offline visibility notice (tools remain visible even when disconnected!)
        if (!isConnected) {
            item {
                CockpitCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lan,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = s.offlineToolsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = s.offlineToolsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(
                            onClick = onNavigateUnit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("uninstall_go_unit_button"),
                        ) {
                            Icon(Icons.Rounded.Lan, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.btnGoToUnitConnect)
                        }
                    }
                }
            }
        }

        // 2. Backup safety reminder linking to Unit -> Backup Vault
        item {
            CockpitCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = s.backupSafeReminderTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        text = s.backupSafeReminderBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onNavigateUnit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uninstall_open_backup_vault_button"),
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.btnOpenBackupVault)
                    }
                }
            }
        }

        // Wave 2 safety block if detected
        state.deviceInfo.waveWarning?.let { warning ->
            item {
                Wave4WarningBanner(
                    title = s.pillWave2Block,
                    body = warning,
                    isCritical = true,
                )
            }
        }

        // 3. Batch Diagnostics & Cleanliness Checks (always visible!)
        item {
            CockpitCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = s.uninstallBatchDiagTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = s.uninstallBatchDiagBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRunFeatureStatus,
                            enabled = isConnected && !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("uninstall_feature_status_button"),
                        ) {
                            Icon(Icons.Rounded.MonitorHeart, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.btnFeatureStatus, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onRunAllCheckClean,
                            enabled = isConnected && !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("uninstall_check_clean_all_button"),
                        ) {
                            Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.btnCheckCleanAll, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // 4. Full Removal Danger Card (uninstall-all.sh) — always visible!
        item {
            CockpitCard(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = s.uninstallAllCardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        text = s.uninstallAllCardBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { showUninstallAllConfirm = true },
                        enabled = isConnected && !isBusy && state.deviceInfo.waveWarning == null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uninstall_all_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.btnUninstallAll, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // 5. Per-Module Controls (Pause/Resume, Single Uninstall, Single check-clean.sh)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionHeader(title = s.uninstallModulesTitle)
                if (!isConnected) {
                    Text(
                        text = s.uninstallModulesOfflineHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(rows, key = { it.id }) { row ->
            val isDisabled = row.status == ModuleInstallStatus.DISABLED
            val canOperate = isConnected && !isBusy && (row.isInstalledOnUnit || isDisabled)
            CockpitCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("uninstall_module_card_${row.prefix}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = row.prefix,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (row.isLegacy) {
                            StatusPill(
                                text = s.pillLegacyModule,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        } else if (isConnected && row.isInstalledOnUnit) {
                            StatusPill(
                                text = if (isDisabled) s.pillDisabled else s.pillInstalled,
                                containerColor = if (isDisabled) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = if (isDisabled) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                leadingDot = true,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { onToggleDisabled(row.id, isDisabled) },
                            enabled = canOperate,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("uninstall_toggle_${row.prefix}"),
                        ) {
                            Icon(
                                imageVector = if (isDisabled) Icons.Rounded.PlayCircleOutline else Icons.Rounded.PauseCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isDisabled) s.btnEnable else s.btnPause, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onUninstallModule(row.id) },
                            enabled = canOperate,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("uninstall_single_${row.prefix}"),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnUninstall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    OutlinedButton(
                        onClick = { onRunCheckClean(row.id) },
                        enabled = isConnected && !isBusy && row.hasCheckClean,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("uninstall_check_clean_${row.prefix}"),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (row.hasCheckClean) s.btnCheckClean else s.btnCheckCleanNotAvailable,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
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
                isActive = isBusy,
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

    if (showUninstallAllConfirm) {
        UninstallAllConfirmDialog(
            state = state,
            onConfirm = {
                showUninstallAllConfirm = false
                onUninstallAll()
            },
            onDismiss = { showUninstallAllConfirm = false },
        )
    }
}
