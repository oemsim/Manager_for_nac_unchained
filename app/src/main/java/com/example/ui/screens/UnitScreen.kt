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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.LocalBackupRecord
import com.example.domain.LocalAppStrings
import com.example.domain.SshConfig
import com.example.domain.SshConnectionState
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState
import com.example.ui.components.BackupVaultCard
import com.example.ui.components.CollapsibleConsoleCard
import com.example.ui.components.DeviceStatusCard
import com.example.ui.components.InteractiveTerminalInputBar
import com.example.ui.components.NacNoticesCard
import com.example.ui.components.RebootConfirmDialog
import com.example.ui.components.SshConnectionCard
import com.example.ui.components.StatusPill
import com.example.ui.components.Wave4WarningBanner

@Composable
fun UnitScreen(
    state: NacUiState,
    onConnectSsh: (SshConfig) -> Unit,
    onDisconnectSsh: () -> Unit,
    onScanNetwork: (Int) -> Unit,
    onVerifyBackups: () -> Unit,
    onRebootNac: () -> Unit,
    onClearLogs: () -> Unit,
    onClearNotices: () -> Unit,
    onSendInteractiveReply: (String) -> Unit,
    onAbortScript: () -> Unit,
    onPullAndSaveBackup: () -> Unit,
    onExportBackupExternal: (LocalBackupRecord) -> Unit,
    onVerifyLocalBackup: (LocalBackupRecord) -> Unit,
    onDeleteLocalBackup: (LocalBackupRecord) -> Unit,
    onRunFeatureStatus: () -> Unit,
    onRunAllCheckClean: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ssh_bridge_1798263372677)
    } else null
    val isConnected = state.sshState == SshConnectionState.CONNECTED
    val isBusy = state.deployProgress.isActive || state.isScriptRunning
    var showRebootConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Modern compact bridge banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                AsyncImage(
                    model = R.drawable.img_ssh_bridge_1798263372677,
                    contentDescription = stringResource(R.string.cd_ssh_bridge),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 6.2f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF101828).copy(alpha = 0.1f),
                                    Color(0xFF101828).copy(alpha = 0.86f),
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.sshBridgeTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "Wave 4 • ${VerifiedBaseline.TESTED_FIRMWARES.joinToString(" / ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD5E1F2),
                        )
                    }
                    when (state.sshState) {
                        SshConnectionState.CONNECTED -> StatusPill(
                            text = s.statusConnected,
                            containerColor = Color(0xFF154E3A).copy(alpha = 0.92f),
                            contentColor = Color(0xFFC8F7E5),
                            leadingDot = true,
                        )
                        SshConnectionState.CONNECTING -> StatusPill(
                            text = s.statusConnecting,
                            containerColor = Color(0xFF1B3A6B).copy(alpha = 0.92f),
                            contentColor = Color(0xFFDCEBFF),
                            leadingDot = true,
                        )
                        SshConnectionState.ERROR -> StatusPill(
                            text = s.statusError,
                            containerColor = Color(0xFF5A1D24).copy(alpha = 0.92f),
                            contentColor = Color(0xFFFFD9DD),
                            leadingDot = true,
                        )
                        SshConnectionState.DISCONNECTED -> StatusPill(
                            text = s.statusDisconnected,
                            containerColor = Color.White.copy(alpha = 0.18f),
                            contentColor = Color.White,
                        )
                    }
                }
            }
        }

        // Critical Wave 2 guard banner if detected
        state.deviceInfo.waveWarning?.let { warning ->
            item {
                Wave4WarningBanner(
                    title = s.pillWave2Block,
                    body = warning,
                    isCritical = true,
                )
            }
        }

        // SSH connection & LAN scan card
        item {
            SshConnectionCard(
                state = state,
                onConnectSsh = onConnectSsh,
                onDisconnectSsh = onDisconnectSsh,
                onScanNetwork = onScanNetwork,
            )
        }

        // Always-visible unit telemetry, backup verify & reboot
        item {
            DeviceStatusCard(
                state = state,
                isConnected = isConnected,
                isBusy = isBusy,
                onVerifyBackups = onVerifyBackups,
                onRequestReboot = { showRebootConfirm = true },
            )
        }

        // Always-visible Factory Backup Vault & v2.1 Read-Only Diagnostics
        item {
            BackupVaultCard(
                isConnected = isConnected,
                isPullingBackup = state.isPullingBackup,
                isBusy = isBusy,
                remoteBackupCount = state.deviceInfo.backupFolders.size,
                backups = state.localBackups,
                onPullAndSaveBackup = onPullAndSaveBackup,
                onExportBackupExternal = onExportBackupExternal,
                onVerifyBackup = onVerifyLocalBackup,
                onDeleteBackup = onDeleteLocalBackup,
                onRunFeatureStatus = onRunFeatureStatus,
                onRunAllCheckClean = onRunAllCheckClean,
            )
        }

        if (state.nacNotices.isNotEmpty()) {
            item {
                NacNoticesCard(
                    notices = state.nacNotices,
                    onClear = onClearNotices,
                )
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

    if (showRebootConfirm) {
        RebootConfirmDialog(
            onConfirm = {
                showRebootConfirm = false
                onRebootNac()
            },
            onDismiss = { showRebootConfirm = false },
        )
    }
}
