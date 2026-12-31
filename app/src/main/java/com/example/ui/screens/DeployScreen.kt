package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.ClusterTypeChoice
import com.example.domain.DeployPreflightChecker
import com.example.domain.FirmwareCompatibility
import com.example.domain.LocalAppStrings
import com.example.domain.ModuleInstallStatus
import com.example.domain.PreflightCode
import com.example.domain.matchesSelectedPrefixes
import com.example.domain.modulePrefixOf
import com.example.domain.overrideCountForFiles
import com.example.domain.SshConfig
import com.example.domain.SshConnectionState
import com.example.domain.VerifiedBaseline
import com.example.data.local.LocalBackupRecord
import com.example.ui.NacUiState
import com.example.ui.components.BackupVaultCard
import com.example.ui.components.CockpitCard
import com.example.ui.components.HelpGuideContent
import com.example.ui.components.InteractiveTerminalInputBar
import com.example.ui.components.NacNoticesCard
import com.example.ui.components.PreInstallConfigCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TerminalConsoleBox
import com.example.ui.components.Wave4WarningBanner
import com.example.ui.components.displayLabel
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeployScreen(
    state: NacUiState,
    onConnectSsh: (SshConfig) -> Unit,
    onDisconnectSsh: () -> Unit,
    onScanNetwork: (Int) -> Unit,
    onDeploySelected: () -> Unit,
    onUninstallAll: () -> Unit,
    onVerifyBackups: () -> Unit,
    onRebootNac: () -> Unit,
    onExportUsb: () -> Unit,
    onClearLogs: () -> Unit,
    onClearNotices: () -> Unit,
    onIncludeInstalledModules: () -> Unit,
    onSendInteractiveReply: (String) -> Unit,
    onAbortScript: () -> Unit,
    onSelectClusterType: (ClusterTypeChoice) -> Unit,
    onToggleAutoAnswerCluster: (Boolean) -> Unit,
    onUpdateConfigOverride: (relativePath: String, key: String, value: String, defaultValue: String) -> Unit,
    onResetConfigOverrides: () -> Unit,
    onConsumeDeployConfirmRequest: () -> Unit = {},
    onPullAndSaveBackup: () -> Unit = {},
    onExportBackupExternal: (LocalBackupRecord) -> Unit = {},
    onVerifyLocalBackup: (LocalBackupRecord) -> Unit = {},
    onDeleteLocalBackup: (LocalBackupRecord) -> Unit = {},
    onRunFeatureStatus: () -> Unit = {},
    onRunAllCheckClean: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_ssh_bridge_1798263372677)
    } else null

    var host by remember { mutableStateOf(state.sshConfig.host) }
    var portText by remember { mutableStateOf(state.sshConfig.port.toString()) }
    var username by remember { mutableStateOf(state.sshConfig.username) }
    var password by remember { mutableStateOf(state.sshConfig.password) }
    var remotePath by remember { mutableStateOf(state.sshConfig.remotePath) }
    var rememberPass by remember { mutableStateOf(state.sshConfig.rememberPassword) }
    var showPassword by remember { mutableStateOf(false) }

    var showRebootConfirm by remember { mutableStateOf(false) }
    var showDeployConfirm by remember { mutableStateOf(false) }
    var showFinalDeployConfirm by remember { mutableStateOf(false) }
    var showModuleConfigSheet by remember { mutableStateOf(false) }
    var showUninstallAllConfirm by remember { mutableStateOf(false) }
    var confirmWave4 by remember { mutableStateOf(false) }
    var confirmParked by remember { mutableStateOf(false) }
    var confirmLicenseRisk by remember { mutableStateOf(false) }

    var advancedSshExpanded by remember { mutableStateOf(state.sshConfig.password.isNotEmpty()) }
    var guideExpanded by remember { mutableStateOf(false) }
    var guideTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.requestOpenDeployConfirm) {
        if (state.requestOpenDeployConfirm) {
            confirmWave4 = false
            confirmParked = false
            confirmLicenseRisk = false
            showDeployConfirm = true
            onConsumeDeployConfirmRequest()
        }
    }

    LaunchedEffect(state.sshConfig.host, state.sshConfig.port, state.sshConfig.username, state.sshConfig.remotePath) {
        if (host.isBlank()) host = state.sshConfig.host
        if (portText.isBlank()) portText = state.sshConfig.port.toString()
        if (username.isBlank()) username = state.sshConfig.username
        if (remotePath.isBlank()) remotePath = state.sshConfig.remotePath
    }

    LaunchedEffect(state.discoveredSshHosts) {
        val firstFound = state.discoveredSshHosts.firstOrNull()?.ip ?: return@LaunchedEffect
        if (host.isBlank() || host.trim() == "192.168.4.1") {
            host = firstFound
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val needsLocalNetPerm = Build.VERSION.SDK_INT >= 37
    var hasLocalNetPerm by remember {
        mutableStateOf(
            !needsLocalNetPerm ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_LOCAL_NETWORK,
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var pendingLocalNetAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    DisposableEffect(lifecycleOwner, needsLocalNetPerm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && needsLocalNetPerm) {
                hasLocalNetPerm = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_LOCAL_NETWORK,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val localNetPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLocalNetPerm = granted
        val action = pendingLocalNetAction
        pendingLocalNetAction = null
        if (granted) {
            action?.invoke()
        }
    }

    fun runWithLocalNetworkPermission(action: () -> Unit) {
        if (!needsLocalNetPerm) {
            action()
            return
        }
        val grantedNow = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_LOCAL_NETWORK,
        ) == PackageManager.PERMISSION_GRANTED
        hasLocalNetPerm = grantedNow
        if (grantedNow) {
            action()
        } else {
            pendingLocalNetAction = action
            localNetPermLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
        }
    }

    val isConnected = state.sshState == SshConnectionState.CONNECTED
    val isConnecting = state.sshState == SshConnectionState.CONNECTING
    val targetCount = if (state.selectedModuleIds.isNotEmpty()) {
        state.selectedModuleIds.size
    } else {
        state.modules.count { !it.isDeprecated }
    }
    val packageReady = state.localPackage?.hasFrameworkFolder == true &&
        state.localPackage.integrityPassed

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Visual bridge illustration header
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
                        .aspectRatio(16f / 7.5f),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xFF0B0E14).copy(alpha = 0.88f),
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
                    Column {
                        Text(
                            text = s.sshBridgeTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = "Wave 4 • ${VerifiedBaseline.TESTED_FIRMWARES.joinToString(" / ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB7C7DC),
                        )
                    }
                    when (state.sshState) {
                        SshConnectionState.CONNECTED -> StatusPill(
                            text = s.statusConnected,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            leadingDot = true,
                        )
                        SshConnectionState.CONNECTING -> StatusPill(
                            text = s.statusConnecting,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            leadingDot = true,
                        )
                        SshConnectionState.ERROR -> StatusPill(
                            text = s.statusError,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            leadingDot = true,
                        )
                        SshConnectionState.DISCONNECTED -> StatusPill(
                            text = s.statusDisconnected,
                            containerColor = Color.White.copy(alpha = 0.14f),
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

        // SSH Connection Form Card
        item {
            CockpitCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = s.sshProfileTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    if (needsLocalNetPerm && !hasLocalNetPerm) {
                        Wave4WarningBanner(
                            title = s.localNetPermTitle,
                            body = s.localNetPermBody,
                            isCritical = true,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    localNetPermLauncher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("grant_local_network_button"),
                            ) {
                                Text(s.btnGrantPermission)
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    )
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.testTag("open_app_settings_button"),
                            ) {
                                Text(s.btnOpenAppSettings)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            label = { Text(s.labelSshHost) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(2.2f)
                                .testTag("ssh_host_input"),
                        )
                        OutlinedTextField(
                            value = portText,
                            onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                            label = { Text(s.labelSshPort) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ssh_port_input"),
                        )
                    }

                    Text(
                        text = s.sshHostHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (state.discoveredSshHosts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = s.discoveredHostsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.discoveredSshHosts, key = { it.ip }) { discovered ->
                                    FilterChip(
                                        selected = host.trim() == discovered.ip,
                                        onClick = { host = discovered.ip },
                                        label = {
                                            Text(
                                                text = discovered.ip,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                            )
                                        },
                                        modifier = Modifier.testTag("discovered_host_${discovered.ip}"),
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = { advancedSshExpanded = !advancedSshExpanded },
                        modifier = Modifier.testTag("ssh_advanced_toggle"),
                    ) {
                        Icon(
                            imageVector = if (advancedSshExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${s.labelSshUser} • ${s.labelSshPassword} • ${s.labelRemotePath}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    AnimatedVisibility(visible = advancedSshExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    label = { Text(s.labelSshUser) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ssh_user_input"),
                                )
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = { password = it },
                                    label = { Text(s.labelSshPassword) },
                                    singleLine = true,
                                    visualTransformation = if (showPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    trailingIcon = {
                                        IconButton(onClick = { showPassword = !showPassword }) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = s.labelSshPassword,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("ssh_password_input"),
                                )
                            }

                            OutlinedTextField(
                                value = remotePath,
                                onValueChange = { remotePath = it },
                                label = { Text(s.labelRemotePath) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ssh_remote_path_input"),
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = rememberPass,
                                    onCheckedChange = { rememberPass = it },
                                    modifier = Modifier.testTag("ssh_remember_password_checkbox"),
                                )
                                Text(
                                    text = s.labelRememberPassword,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isConnected) {
                            OutlinedButton(
                                onClick = onDisconnectSsh,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ssh_disconnect_button"),
                            ) {
                                Icon(Icons.Rounded.LinkOff, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(s.btnDisconnect)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = {
                                    val port = portText.toIntOrNull() ?: 22
                                    runWithLocalNetworkPermission { onScanNetwork(port) }
                                },
                                enabled = !state.isScanningNetwork && !isConnecting,
                                modifier = Modifier.testTag("ssh_scan_network_button"),
                            ) {
                                if (state.isScanningNetwork) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (state.isScanningNetwork) s.btnScanningNac else s.btnFindNac,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Button(
                                onClick = {
                                    val cfg = SshConfig(
                                        host = host.trim(),
                                        port = portText.toIntOrNull() ?: 22,
                                        username = username.trim().ifBlank { "root" },
                                        password = password,
                                        remotePath = remotePath.trim().ifBlank { VerifiedBaseline.REMOTE_STAGE_PATH },
                                        rememberPassword = rememberPass,
                                    )
                                    runWithLocalNetworkPermission { onConnectSsh(cfg) }
                                },
                                enabled = !isConnecting && host.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ssh_connect_button"),
                            ) {
                                if (isConnecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(Icons.Rounded.Link, null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isConnecting) s.statusConnecting else s.btnConnectScan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Device Telemetry & Preflight Checks when connected
        if (isConnected) {
            item {
                CockpitCard(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = s.preflightTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            when (state.deviceInfo.firmwareCompatibility) {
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
                                    text = s.pillUnknownFw,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            text = "${s.labelArch}: ${state.deviceInfo.architecture.ifBlank { "?" }}  •  ${s.pillInstalled}: ${state.deviceInfo.installedComponents.size.coerceAtLeast(state.installedCount)}  •  ${s.pillDisabled}: ${state.disabledCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = buildString {
                                append("Firmware: ${state.deviceInfo.firmwareHint.ifBlank { "?" }}\n")
                                append("${s.labelFreeTemp}: ${state.deviceInfo.freeSpaceTemp.ifBlank { "?" }}  •  ${s.labelBackups}: ${state.deviceInfo.backupFolders.size}\n")
                                append("${s.labelRemotePkg}: install-all/_framework=${if (state.deviceInfo.hasRemotePackage) s.labelPresent else s.labelMissing}, uninstall-all=${if (state.deviceInfo.hasRemoteUninstallAll) s.labelPresent else s.labelMissing}\n")
                                append("Framework: boot-apply.sh=${if (state.deviceInfo.hasBootApply) s.labelPresent else s.labelMissing}, preload-sync.sh=${if (state.deviceInfo.hasPreloadSync) s.labelPresent else s.labelMissing}\n")
                                append("${s.labelService} (${VerifiedBaseline.SERVICE_NAME}): ${state.deviceInfo.serviceState.ifBlank { s.labelMissing }}")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val detectedHint = state.deviceInfo.installedVersionHint
                        val isOlderInstalledVersion = remember(detectedHint) {
                            DeployPreflightChecker.isOlderThanVerifiedBaseline(detectedHint)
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
                                    "${s.labelNoVersionFile}${if (state.deviceInfo.bootApplyMeta.isNotBlank()) " (${state.deviceInfo.bootApplyMeta})" else ""}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (isOlderInstalledVersion) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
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
                        if (state.deviceInfo.backupFolders.isNotEmpty()) {
                            Text(
                                text = "${s.labelBackupFolders}: ${state.deviceInfo.backupFolders.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val knownModuleIds = remember(state.modules) { state.modules.map { it.id }.toSet() }
                        if (state.deviceInfo.installedComponents.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${s.labelInstalledComponents} (${state.deviceInfo.installedComponents.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                state.deviceInfo.installedComponents.forEach { comp ->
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
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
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
                                                    append(if (comp.status == ModuleInstallStatus.DISABLED) s.pillDisabled else s.pillInstalled)
                                                    if (comp.versionHint.isNotBlank()) {
                                                        append(" • ")
                                                        append(s.labelInstalledVersionFmt.format(comp.versionHint))
                                                    }
                                                    append(" • ")
                                                    append(if (comp.hasBackup) s.labelBackupOk else s.labelBackupMissing)
                                                    append(" • ")
                                                    append(if (comp.hasRemoteUninstallScript) s.labelScriptOk else s.labelScriptMissing)
                                                    if (comp.modifiedHint.isNotBlank()) append(" • ${comp.modifiedHint}")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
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
                        OutlinedButton(
                            onClick = onVerifyBackups,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("verify_backups_button"),
                        ) {
                            Icon(Icons.Rounded.FolderCopy, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.btnVerifyBackups)
                        }
                        if (
                            state.deviceInfo.installedComponents.isNotEmpty() ||
                            state.deviceInfo.hasFrameworkService ||
                            state.deviceInfo.hasRemoteUninstallAll
                        ) {
                            OutlinedButton(
                                onClick = { showUninstallAllConfirm = true },
                                enabled = isConnected && !state.deployProgress.isActive && !state.isScriptRunning && state.deviceInfo.waveWarning == null,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("uninstall_all_button"),
                            ) {
                                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(s.btnUninstallAll, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        // Durable Factory Backup Vault & v2.1 Read-Only Diagnostics
        item {
            BackupVaultCard(
                isConnected = isConnected,
                isPullingBackup = state.isPullingBackup,
                isBusy = state.deployProgress.isActive || state.isScriptRunning,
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

        // Collapsible Pre-Install Configuration Card (scoped to selected modules)
        item {
            val targetModuleIds = if (state.selectedModuleIds.isNotEmpty()) {
                state.selectedModuleIds
            } else {
                state.modules.filter { !it.isDeprecated }.map { it.id }.toSet()
            }
            val selectedModulePrefixes = targetModuleIds.mapNotNull { id ->
                modulePrefixOf(id).takeIf { it.isNotBlank() }
            }.toSet()
            val isModule06Installed = state.deviceInfo.installedComponents.any {
                it.id.startsWith("06_") || it.id == "06"
            } || state.modules.any {
                it.numberPrefix == "06" && (
                    it.installStatus == ModuleInstallStatus.INSTALLED ||
                        it.installStatus == ModuleInstallStatus.DISABLED
                    )
            }
            PreInstallConfigCard(
                config = state.preInstallConfig,
                editableConfigFiles = state.editableConfigFiles,
                selectedModulePrefixes = selectedModulePrefixes,
                isModule06Installed = isModule06Installed,
                onSelectClusterType = onSelectClusterType,
                onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                onUpdateConfigOverride = onUpdateConfigOverride,
                onResetConfigOverrides = onResetConfigOverrides,
            )
        }

        // Deploy & Manual USB Export Card
        item {
            CockpitCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = s.deployCardTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            state.localPackage == null -> "${s.deployNeedDownload} (${VerifiedBaseline.VERIFIED_RELEASE_TAG})"
                            !state.localPackage.integrityPassed -> s.deployIntegrityFailed
                            else -> "${state.localPackage.branch} • ${state.localPackage.fileCount} • MD5: ${state.localPackage.archiveMd5.take(8)}…\n${s.deployReadyDesc}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.localPackage != null && !state.localPackage.integrityPassed) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )

                    if (state.missingInstalledFromSelection.isNotEmpty()) {
                        Wave4WarningBanner(
                            title = s.v16NoMixTitle,
                            body = s.v16NoMixBody,
                            isCritical = true,
                        )
                    } else {
                        Text(
                            text = "${s.v16NoMixTitle}: ${s.v16NoMixBody}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.missingInstalledFromSelection.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = onIncludeInstalledModules,
                            modifier = Modifier
                                .fillMaxWidth()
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

                    state.remoteVerificationReport?.let { vr ->
                        CockpitCard(
                            containerColor = if (vr.passed) {
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                            },
                            borderColor = if (vr.passed) {
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                            },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (vr.passed) {
                                        s.remoteVerifyPassedFmt.format(vr.matchedCount, vr.totalChecked)
                                    } else {
                                        s.remoteVerifyFailed
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (vr.passed) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                )
                                if (vr.usedFallbackWarning != null) {
                                    Text(
                                        text = vr.usedFallbackWarning,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                if (!vr.passed) {
                                    Text(
                                        text = s.verifyMismatchSummaryFmt.format(
                                            vr.missingFiles.size,
                                            vr.sizeMismatches.size,
                                            vr.md5Mismatches.size,
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }

                    if (state.deployProgress.isActive) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { state.deployProgress.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small),
                            )
                            Text(
                                text = state.deployProgress.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                confirmWave4 = false
                                confirmParked = false
                                confirmLicenseRisk = false
                                showDeployConfirm = true
                            },
                            enabled = isConnected && packageReady && !state.deployProgress.isActive && state.deviceInfo.waveWarning == null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("deploy_to_car_button"),
                        ) {
                            Icon(Icons.Rounded.RocketLaunch, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(s.btnInstallToCarFmt.format(targetCount), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        FilledTonalButton(
                            onClick = { showRebootConfirm = true },
                            enabled = isConnected && !state.deployProgress.isActive,
                            modifier = Modifier.testTag("reboot_nac_button"),
                        ) {
                            Icon(Icons.Rounded.PowerSettingsNew, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnReboot)
                        }
                    }

                    OutlinedButton(
                        onClick = onExportUsb,
                        enabled = packageReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deploy_export_usb_button"),
                    ) {
                        Icon(Icons.Rounded.SaveAlt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.btnExportUsbZip)
                    }
                }
            }
        }

        // Expandable exact README steps: Yükleme / Güncelleme / Kaldırma
        item {
            CockpitCard(onClick = { guideExpanded = !guideExpanded }) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = s.guideTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Icon(
                            imageVector = if (guideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = s.guideTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    AnimatedVisibility(visible = guideExpanded) {
                        HelpGuideContent(
                            initialTab = guideTab,
                            compact = true,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }
        }

        // Prominent NAC Warnings, Errors & Instructions Summary
        if (state.nacNotices.isNotEmpty()) {
            item {
                NacNoticesCard(
                    notices = state.nacNotices,
                    onClear = onClearNotices,
                )
            }
        }

        // Live Terminal Output
        item {
            SectionHeader(
                title = s.terminalTitle,
                trailing = {
                    Row {
                        IconButton(
                            onClick = {
                                val text = state.terminalLogs.joinToString("\n")
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("NAC SSH Logs", text))
                            },
                            enabled = state.terminalLogs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = s.cdCopyLogs)
                        }
                        IconButton(
                            onClick = onClearLogs,
                            enabled = state.terminalLogs.isNotEmpty(),
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = s.cdClearLogs)
                        }
                    }
                },
            )
        }

        item {
            TerminalConsoleBox(
                lines = state.terminalLogs,
                emptyText = s.emptyLogsBody,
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

    val targetModuleIdsForDialogs = remember(state.selectedModuleIds, state.modules) {
        if (state.selectedModuleIds.isNotEmpty()) {
            state.selectedModuleIds
        } else {
            state.modules.filter { !it.isDeprecated }.map { it.id }.toSet()
        }
    }
    val targetPrefixesForDialogs = remember(targetModuleIdsForDialogs) {
        targetModuleIdsForDialogs.mapNotNull { id ->
            modulePrefixOf(id).takeIf { it.isNotBlank() }
        }.toSet()
    }
    val isModule06InstalledForDialogs = remember(state.deviceInfo.installedComponents, state.modules) {
        state.deviceInfo.installedComponents.any {
            it.id.startsWith("06_") || it.id == "06"
        } || state.modules.any {
            it.numberPrefix == "06" && (
                it.installStatus == ModuleInstallStatus.INSTALLED ||
                    it.installStatus == ModuleInstallStatus.DISABLED
                )
        }
    }

    if (showDeployConfirm) {
        val missingInstalled = state.missingInstalledFromSelection
        val allChecked = confirmWave4 && confirmParked && confirmLicenseRisk
        AlertDialog(
            onDismissRequest = { showDeployConfirm = false },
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
                            modifier = Modifier.fillMaxWidth(),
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
                    val confirmVisibleFiles = state.editableConfigFiles.filter {
                        it.matchesSelectedPrefixes(targetPrefixesForDialogs)
                    }
                    val confirmOverrideCount = state.preInstallConfig.overrideCountForFiles(confirmVisibleFiles)
                    val confirmSummary = if ("06" in targetPrefixesForDialogs) {
                        s.preInstallSummaryFmt.format(
                            state.preInstallConfig.clusterType.displayLabel(s),
                            confirmOverrideCount,
                        )
                    } else {
                        s.preInstallSelectedSummaryFmt.format(
                            targetPrefixesForDialogs.size,
                            confirmOverrideCount,
                        )
                    }
                    Text(
                        text = confirmSummary,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            showDeployConfirm = false
                            showModuleConfigSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("deploy_confirm_configure_modules_button"),
                    ) {
                        Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.btnConfigureModules, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SafetyCheckRow(
                        checked = confirmWave4,
                        onCheckedChange = { confirmWave4 = it },
                        text = s.safetyCheckWave4,
                    )
                    SafetyCheckRow(
                        checked = confirmParked,
                        onCheckedChange = { confirmParked = it },
                        text = s.safetyCheckParked,
                    )
                    SafetyCheckRow(
                        checked = confirmLicenseRisk,
                        onCheckedChange = { confirmLicenseRisk = it },
                        text = s.safetyCheckRisk,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeployConfirm = false
                        showFinalDeployConfirm = true
                    },
                    enabled = allChecked,
                    modifier = Modifier.testTag("deploy_step1_continue_button"),
                ) { Text(s.btnContinueToFinalConfirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDeployConfirm = false }) { Text(s.actionCancel) }
            },
        )
    }

    if (showFinalDeployConfirm) {
        val knownIds = remember(state.modules) { state.modules.map { it.id }.toSet() }
        val preflight = remember(
            state.sshState,
            state.localPackage,
            state.deviceInfo,
            targetModuleIdsForDialogs,
            state.missingInstalledFromSelection,
            knownIds,
            state.preInstallConfig,
            state.editableConfigFiles,
        ) {
            DeployPreflightChecker.evaluateDeployPreflight(
                sshConnected = isConnected,
                localPackage = state.localPackage,
                deviceInfo = state.deviceInfo,
                targetModuleIds = targetModuleIdsForDialogs,
                missingInstalledIds = state.missingInstalledFromSelection,
                knownModuleIds = knownIds,
                preInstallConfig = state.preInstallConfig,
                editableConfigFiles = state.editableConfigFiles,
            )
        }
        val detectedVerDisplay = state.deviceInfo.installedVersionHint.ifBlank { s.pillUnknownFw }
        AlertDialog(
            onDismissRequest = { showFinalDeployConfirm = false },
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
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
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
                                        modifier = Modifier.fillMaxWidth(),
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
                        onClick = {
                            showFinalDeployConfirm = false
                            showModuleConfigSheet = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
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
                    onClick = {
                        showFinalDeployConfirm = false
                        onDeploySelected()
                    },
                    enabled = preflight.canProceed,
                    modifier = Modifier.testTag("final_confirm_install_button"),
                ) {
                    Text(s.btnFinalConfirmInstall)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showFinalDeployConfirm = false },
                    modifier = Modifier.testTag("final_confirm_cancel_button"),
                ) {
                    Text(s.actionCancel)
                }
            },
        )
    }

    if (showModuleConfigSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showModuleConfigSheet = false },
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
                    selectedModulePrefixes = targetPrefixesForDialogs,
                    isModule06Installed = isModule06InstalledForDialogs,
                    onSelectClusterType = onSelectClusterType,
                    onToggleAutoAnswerCluster = onToggleAutoAnswerCluster,
                    onUpdateConfigOverride = onUpdateConfigOverride,
                    onResetConfigOverrides = onResetConfigOverrides,
                    initiallyExpanded = true,
                )
                Button(
                    onClick = { showModuleConfigSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("module_config_sheet_done_button"),
                ) {
                    Text(s.btnDoneConfiguring)
                }
            }
        }
    }

    if (showRebootConfirm) {
        AlertDialog(
            onDismissRequest = { showRebootConfirm = false },
            icon = { Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null) },
            title = { Text(s.rebootDialogTitle) },
            text = {
                Text(s.rebootDialogBody)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRebootConfirm = false
                        onRebootNac()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                ) { Text(s.btnReboot) }
            },
            dismissButton = {
                TextButton(onClick = { showRebootConfirm = false }) { Text(s.actionCancel) }
            },
        )
    }

    if (showUninstallAllConfirm) {
        val installedList = state.deviceInfo.installedComponents
        val versionMismatch = DeployPreflightChecker.shouldWarnUninstallVersionMismatch(state.deviceInfo)
        val hasMissingBackups = installedList.any { !it.hasBackup }
        AlertDialog(
            onDismissRequest = { showUninstallAllConfirm = false },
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
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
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
                    if (!state.deviceInfo.hasRemoteUninstallAll && state.localPackage?.integrityPassed == true) {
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
                    onClick = {
                        showUninstallAllConfirm = false
                        onUninstallAll()
                    },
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
                    onClick = { showUninstallAllConfirm = false },
                    modifier = Modifier.testTag("cancel_uninstall_all_button"),
                ) {
                    Text(s.actionCancel)
                }
            },
        )
    }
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
