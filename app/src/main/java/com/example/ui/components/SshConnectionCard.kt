package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.LocalAppStrings
import com.example.domain.SshConfig
import com.example.domain.SshConnectionState
import com.example.domain.VerifiedBaseline
import com.example.ui.NacUiState
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SshConnectionCard(
    state: NacUiState,
    onConnectSsh: (SshConfig) -> Unit,
    onDisconnectSsh: () -> Unit,
    onScanNetwork: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var host by remember { mutableStateOf(state.sshConfig.host) }
    var portText by remember { mutableStateOf(state.sshConfig.port.toString()) }
    var username by remember { mutableStateOf(state.sshConfig.username) }
    var password by remember { mutableStateOf(state.sshConfig.password) }
    var remotePath by remember { mutableStateOf(state.sshConfig.remotePath) }
    var rememberPass by remember { mutableStateOf(state.sshConfig.rememberPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var advancedExpanded by remember { mutableStateOf(state.sshConfig.password.isNotEmpty()) }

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
        if (granted) action?.invoke()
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

    CockpitCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = s.sshProfileTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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
                            .heightIn(min = 48.dp)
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_app_settings_button"),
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
                    shape = MaterialTheme.shapes.small,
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
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ssh_port_input"),
                )
            }

            Text(
                text = s.sshHostHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (state.discoveredSshHosts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = s.discoveredHostsLabel,
                        style = MaterialTheme.typography.labelMedium,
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
                onClick = { advancedExpanded = !advancedExpanded },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ssh_advanced_toggle"),
            ) {
                Icon(
                    imageVector = if (advancedExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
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

            AnimatedVisibility(visible = advancedExpanded) {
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
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ssh_user_input"),
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(s.labelSshPassword) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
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
                        shape = MaterialTheme.shapes.small,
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
                            .heightIn(min = 48.dp)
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
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ssh_scan_network_button"),
                    ) {
                        if (state.isScanningNetwork) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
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
                            .heightIn(min = 48.dp)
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
