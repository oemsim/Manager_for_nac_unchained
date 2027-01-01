package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ClusterTypeChoice
import com.example.domain.DeployPreflightChecker
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleInstallStatus
import com.example.domain.PreflightCode
import com.example.domain.matchesSelectedPrefixes
import com.example.domain.modulePrefixOf
import com.example.domain.overrideCountForFiles
import com.example.ui.NacUiState

@Composable
fun InstallStep1ConfirmDialog(
    state: NacUiState,
    targetCount: Int,
    targetPrefixes: Set<String>,
    confirmWave4: Boolean,
    confirmParked: Boolean,
    confirmLicenseRisk: Boolean,
    onConfirmWave4Change: (Boolean) -> Unit,
    onConfirmParkedChange: (Boolean) -> Unit,
    onConfirmLicenseRiskChange: (Boolean) -> Unit,
    onIncludeInstalledModules: () -> Unit,
    onOpenConfigureModules: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val missingInstalled = state.missingInstalledFromSelection
    val allChecked = confirmWave4 && confirmParked && confirmLicenseRisk
    val confirmVisibleFiles = state.editableConfigFiles.filter {
        it.matchesSelectedPrefixes(targetPrefixes)
    }
    val confirmOverrideCount = state.preInstallConfig.overrideCountForFiles(confirmVisibleFiles)
    val confirmSummary = if ("06" in targetPrefixes) {
        s.preInstallSummaryFmt.format(
            state.preInstallConfig.clusterType.displayLabel(s),
            confirmOverrideCount,
        )
    } else {
        s.preInstallSelectedSummaryFmt.format(
            targetPrefixes.size,
            confirmOverrideCount,
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Shield, contentDescription = null) },
        title = { Text(s.safetyDialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (missingInstalled.isNotEmpty()) {
                    Wave4WarningBanner(
                        title = s.mixRiskTitle,
                        body = "${s.mixRiskBody}\n${missingInstalled.joinToString(", ")}",
                        isCritical = true,
                    )
                    FilledTonalButton(
                        onClick = onIncludeInstalledModules,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            s.btnIncludeInstalledFmt.format(
                                missingInstalled.size,
                                missingInstalled.joinToString(", ") { it.take(2) },
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = s.safetyIntroFmt.format(targetCount),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = confirmSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onOpenConfigureModules,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("deploy_confirm_configure_modules_button"),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.btnConfigureModules, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                SafetyCheckRow(confirmWave4, onConfirmWave4Change, s.safetyCheckWave4)
                SafetyCheckRow(confirmParked, onConfirmParkedChange, s.safetyCheckParked)
                SafetyCheckRow(confirmLicenseRisk, onConfirmLicenseRiskChange, s.safetyCheckRisk)
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                enabled = allChecked,
                modifier = Modifier.testTag("deploy_step1_continue_button"),
            ) { Text(s.btnContinueToFinalConfirm) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.actionCancel) }
        },
    )
}

@Composable
fun InstallFinalConfirmDialog(
    state: NacUiState,
    isConnected: Boolean,
    targetModuleIds: Set<String>,
    onIncludeInstalledModules: () -> Unit,
    onOpenConfigureModules: () -> Unit,
    onConfirmInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val knownIds = remember(state.modules) { state.modules.map { it.id }.toSet() }
    val preflight = remember(
        state.sshState,
        state.localPackage,
        state.deviceInfo,
        targetModuleIds,
        state.missingInstalledFromSelection,
        knownIds,
        state.preInstallConfig,
        state.editableConfigFiles,
    ) {
        DeployPreflightChecker.evaluateDeployPreflight(
            sshConnected = isConnected,
            localPackage = state.localPackage,
            deviceInfo = state.deviceInfo,
            targetModuleIds = targetModuleIds,
            missingInstalledIds = state.missingInstalledFromSelection,
            knownModuleIds = knownIds,
            preInstallConfig = state.preInstallConfig,
            editableConfigFiles = state.editableConfigFiles,
        )
    }
    val detectedVerDisplay = state.deviceInfo.installedVersionHint.ifBlank { s.pillUnknownFw }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (preflight.canProceed) Icons.Rounded.WarningAmber else Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = if (preflight.canProceed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(s.finalConfirmTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = s.finalConfirmBodyFmt.format(preflight.targetCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = s.finalConfirmMetaFmt.format(
                        preflight.targetCount,
                        preflight.overrideCount,
                        preflight.backupCount,
                        detectedVerDisplay,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (preflight.blockers.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("final_confirm_blockers_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = s.preflightBlockersTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            preflight.blockers.forEach { blocker ->
                                Text(
                                    text = "• ${s.preflightMessage(blocker.code)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            Text(
                                text = s.preflightBlockedNote,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                if (preflight.warnings.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("final_confirm_warnings_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = s.preflightWarningsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            preflight.warnings.forEach { warning ->
                                Text(
                                    text = "• ${s.preflightMessage(warning.code)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            if (preflight.warnings.any { it.code == PreflightCode.MIXED_MODULES_RISK }) {
                                FilledTonalButton(
                                    onClick = onIncludeInstalledModules,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        s.btnIncludeInstalledFmt.format(
                                            preflight.missingInstalledIds.size,
                                            preflight.missingInstalledIds.joinToString(", ") { it.take(2) },
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenConfigureModules,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("final_confirm_configure_modules_button"),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.btnConfigureModules, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmInstall,
                enabled = preflight.canProceed,
                modifier = Modifier.testTag("final_confirm_install_button"),
            ) {
                Text(s.btnFinalConfirmInstall)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("final_confirm_cancel_button"),
            ) {
                Text(s.actionCancel)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleConfigBottomSheet(
    state: NacUiState,
    targetPrefixes: Set<String>,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetConfigOverrides: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isModule06Installed = remember(state.deviceInfo.installedComponents, state.modules) {
        state.deviceInfo.installedComponents.any {
            it.id.startsWith("06_") || it.id == "06"
        } || state.modules.any {
            it.numberPrefix == "06" && (
                it.installStatus == ModuleInstallStatus.INSTALLED ||
                    it.installStatus == ModuleInstallStatus.DISABLED
                )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("module_config_bottom_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PreInstallConfigCard(
                config = state.preInstallConfig,
                editableConfigFiles = state.editableConfigFiles,
                selectedModulePrefixes = targetPrefixes,
                isModule06Installed = isModule06Installed,
                onSelectClusterType = onSelectClusterType,
                onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                onUpdateConfigOverride = onUpdateConfigOverride,
                onResetConfigOverrides = onResetConfigOverrides,
                initiallyExpanded = true,
            )
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("module_config_sheet_done_button"),
            ) {
                Text(s.btnDoneConfiguring)
            }
        }
    }
}

@Composable
fun RebootConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null) },
        title = { Text(s.rebootDialogTitle) },
        text = { Text(s.rebootDialogBody) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            ) { Text(s.btnReboot) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.actionCancel) }
        },
    )
}

@Composable
fun UninstallAllConfirmDialog(
    state: NacUiState,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val installedList = state.deviceInfo.installedComponents
    val versionMismatch = DeployPreflightChecker.shouldWarnUninstallVersionMismatch(state.deviceInfo)
    val hasMissingBackups = installedList.any { !it.hasBackup }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = { Text(s.uninstallAllDialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val bodyText = if (installedList.isNotEmpty()) {
                    s.uninstallAllDialogBodyFmt.format(
                        installedList.size,
                        installedList.joinToString(", ") { it.id },
                    )
                } else {
                    s.uninstallAllDialogEmptyBody
                }
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = s.uninstallAllBackupStatusFmt.format(state.deviceInfo.backupFolders.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "• ${s.uninstallAllConfigLossWarning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        if (hasMissingBackups) {
                            Text(
                                text = "• ${s.preflightWarnMissingBackups}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        if (versionMismatch) {
                            Text(
                                text = "• ${s.uninstallAllVersionMismatchWarning}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                if (!state.deviceInfo.hasRemoteUninstallAll && state.localPackage?.isReadyForVerifiedDeploy == true) {
                    Text(
                        text = s.uninstallAllUploadNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_uninstall_all_button"),
            ) {
                Text(s.btnUninstallAll)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_uninstall_all_button"),
            ) {
                Text(s.actionCancel)
            }
        },
    )
}

@Composable
private fun SafetyCheckRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

fun targetModuleIdsFor(state: NacUiState): Set<String> =
    if (state.selectedModuleIds.isNotEmpty()) {
        state.selectedModuleIds
    } else {
        state.modules.filter { !it.isDeprecated }.map { it.id }.toSet()
    }

fun targetPrefixesFor(ids: Set<String>): Set<String> =
    ids.mapNotNull { id -> modulePrefixOf(id).takeIf { it.isNotBlank() } }.toSet()
