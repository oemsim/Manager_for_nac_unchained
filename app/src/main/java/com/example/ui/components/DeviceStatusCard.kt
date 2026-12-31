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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DeployPreflightChecker
import com.example.domain.FirmwareCompatibility
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleInstallStatus
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState

@Composable
fun DeviceStatusCard(
    state: NacUiState,
    isConnected: Boolean,
    isBusy: Boolean,
    onVerifyBackups: () -> Unit,
    onRequestReboot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val info = state.deviceInfo
    val knownModuleIds = remember(state.modules) { state.modules.map { it.id }.toSet() }
    val detectedHint = info.installedVersionHint
    val isOlderInstalledVersion = remember(detectedHint) {
        DeployPreflightChecker.isOlderThanVerifiedBaseline(detectedHint)
    }

    CockpitCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = if (isConnected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = s.preflightTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when (info.firmwareCompatibility) {
                    FirmwareCompatibility.TESTED_WAVE4 -> StatusPill(
                        text = s.pillTestedFw,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    FirmwareCompatibility.UNVERIFIED_WAVE4 -> StatusPill(
                        text = s.pillUnverifiedFw,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    FirmwareCompatibility.FORBIDDEN_WAVE2 -> StatusPill(
                        text = s.pillWave2Block,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    FirmwareCompatibility.UNKNOWN -> StatusPill(
                        text = if (isConnected) s.pillUnknownFw else s.statusDisconnected,
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isConnected) {
                // Clean key-value summary grid instead of a monospace wall of text
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoPairRow(s.labelArch, info.architecture.ifBlank { "—" })
                    InfoPairRow("Firmware", info.firmwareHint.ifBlank { "—" })
                    InfoPairRow(s.labelFreeTemp, info.freeSpaceTemp.ifBlank { "—" })
                    InfoPairRow(s.labelBackups, "${info.backupFolders.size}")
                    InfoPairRow(
                        s.labelService,
                        "${VerifiedBaseline.SERVICE_NAME} • ${info.serviceState.ifBlank { s.labelMissing }}",
                    )
                    InfoPairRow(
                        s.labelRemotePkg,
                        "install-all=${if (info.hasRemotePackage) s.labelPresent else s.labelMissing} • uninstall-all=${if (info.hasRemoteUninstallAll) s.labelPresent else s.labelMissing}",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (detectedHint.isNotBlank()) {
                            "${s.labelVersionHint}: $detectedHint"
                        } else {
                            "${s.labelNoVersionFile}${if (info.bootApplyMeta.isNotBlank()) " (${info.bootApplyMeta})" else ""}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOlderInstalledVersion) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    if (isOlderInstalledVersion) {
                        StatusPill(
                            text = s.pillOldVersion,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }

                if (info.installedComponents.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(
                        text = "${s.labelInstalledComponents} (${info.installedComponents.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        info.installedComponents.forEach { comp ->
                            val isLegacy = comp.id !in knownModuleIds
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = comp.id,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isLegacy) {
                                            StatusPill(
                                                text = s.pillLegacyModule,
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(if (comp.hasBackup) s.labelBackupOk else s.labelBackupMissing)
                                            append(" • ")
                                            append(if (comp.hasRemoteUninstallScript) s.labelScriptOk else s.labelScriptMissing)
                                            if (comp.versionHint.isNotBlank()) append(" • ${comp.versionHint}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                StatusPill(
                                    text = if (comp.status == ModuleInstallStatus.DISABLED) s.pillOff else s.pillActive,
                                    containerColor = if (comp.status == ModuleInstallStatus.DISABLED) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    },
                                    contentColor = if (comp.status == ModuleInstallStatus.DISABLED) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = s.offlineToolsBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onVerifyBackups,
                    enabled = isConnected && !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("verify_backups_button"),
                ) {
                    Icon(Icons.Rounded.FolderCopy, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.btnVerifyBackups, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = onRequestReboot,
                    enabled = isConnected && !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reboot_nac_button"),
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.btnReboot, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
