package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.domain.AppLanguage
import com.example.domain.AppSettings
import com.example.domain.LocalAppStrings
import com.example.domain.SshConfig
import com.example.domain.ThemeMode
import com.example.domain.VerifiedBaseline
import com.example.ui.components.CockpitCard
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    sshConfig: SshConfig,
    isCheckingAppUpdate: Boolean,
    onCheckAppUpdate: (repoInput: String) -> Unit,
    onSave: (AppSettings, SshConfig) -> Unit,
    onOpenHelp: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenChangelog: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val s = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var owner by remember(settings) { mutableStateOf(settings.repoOwner) }
    var repo by remember(settings) { mutableStateOf(settings.repoName) }
    var branch by remember(settings) { mutableStateOf(settings.repoBranch) }
    var autoCheck by remember(settings) { mutableStateOf(settings.autoCheckOnLaunch) }
    var appUpdateRepo by remember(settings) { mutableStateOf(settings.appUpdateRepo) }
    var autoCheckAppUpdates by remember(settings) { mutableStateOf(settings.autoCheckAppUpdates) }
    var themeMode by remember(settings) { mutableStateOf(settings.themeMode) }
    var language by remember(settings) { mutableStateOf(settings.language) }

    var sshHost by remember(sshConfig) { mutableStateOf(sshConfig.host) }
    var sshPort by remember(sshConfig) { mutableStateOf(sshConfig.port.toString()) }
    var sshUser by remember(sshConfig) { mutableStateOf(sshConfig.username) }
    var sshRemotePath by remember(sshConfig) { mutableStateOf(sshConfig.remotePath) }
    var rememberPassword by remember(sshConfig) { mutableStateOf(sshConfig.rememberPassword) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Scrollable grouped content
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                // 1. Appearance & Language
                SettingsSectionCard(
                    title = s.settingsSectionAppearance,
                    icon = Icons.Rounded.Palette,
                ) {
                    Text(
                        text = s.labelLanguage,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppLanguage.entries) { lang ->
                            val label = if (lang == AppLanguage.SYSTEM) {
                                "${s.autoLanguageLabel} (${lang.resolve().nativeLabel})"
                            } else {
                                lang.nativeLabel
                            }
                            FilterChip(
                                selected = language == lang,
                                onClick = { language = lang },
                                label = { Text(label) },
                                modifier = Modifier.testTag("settings_lang_${lang.code}"),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    Text(
                        text = s.labelThemeMode,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeMode.entries) { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { themeMode = mode },
                                label = { Text(s.themeLabel(mode)) },
                                modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }

                // 2. GitHub Source Repository
                SettingsSectionCard(
                    title = s.settingsSectionRepo,
                    icon = Icons.Rounded.Code,
                    trailing = {
                        TextButton(
                            onClick = {
                                owner = VerifiedBaseline.REPO_OWNER
                                repo = VerifiedBaseline.REPO_NAME
                                branch = "main"
                            },
                            modifier = Modifier.testTag("settings_reset_repo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(s.btnResetDefaults)
                        }
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = owner,
                            onValueChange = { owner = it },
                            label = { Text(s.labelRepoOwner) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = repo,
                            onValueChange = { repo = it },
                            label = { Text(s.labelRepoName) },
                            singleLine = true,
                            modifier = Modifier.weight(1.2f),
                        )
                    }
                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it },
                        label = { Text(s.labelRepoBranch) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.labelAutoCheck,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.settingsAutoCheckSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autoCheck,
                            onCheckedChange = { autoCheck = it },
                            modifier = Modifier.testTag("settings_auto_check_switch"),
                        )
                    }
                }

                // 3. Default SSH Connection Profile
                SettingsSectionCard(
                    title = s.settingsSectionSsh,
                    icon = Icons.Rounded.Terminal,
                ) {
                    Text(
                        text = s.settingsSshHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = sshHost,
                            onValueChange = { sshHost = it },
                            label = { Text(s.labelSshHost) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                        )
                        OutlinedTextField(
                            value = sshPort,
                            onValueChange = { sshPort = it.filter(Char::isDigit).take(5) },
                            label = { Text(s.labelSshPort) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = sshUser,
                            onValueChange = { sshUser = it },
                            label = { Text(s.labelSshUser) },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f),
                        )
                        OutlinedTextField(
                            value = sshRemotePath,
                            onValueChange = { sshRemotePath = it },
                            label = { Text(s.labelRemotePath) },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = s.labelRememberPassword,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = rememberPassword,
                            onCheckedChange = { rememberPassword = it },
                            modifier = Modifier.testTag("settings_remember_password_switch"),
                        )
                    }
                }

                // 4. Help & Information
                SettingsSectionCard(
                    title = s.settingsSectionHelpInfo,
                    icon = Icons.Rounded.Info,
                ) {
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = s.btnOpenHelp,
                        onClick = onOpenHelp,
                        testTag = "settings_open_help_button",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Gavel,
                        title = s.btnOpenLegal,
                        onClick = onOpenLegal,
                        testTag = "settings_open_legal_button",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SettingsNavRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = s.btnOpenChangelog,
                        onClick = onOpenChangelog,
                        testTag = "settings_open_changelog_button",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = s.labelAppVersion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val versionLabel = if (BuildConfig.VERSION_NAME.contains("-b${BuildConfig.VERSION_CODE}")) {
                            "v${BuildConfig.VERSION_NAME} • ${VerifiedBaseline.VERIFIED_RELEASE_TAG}"
                        } else {
                            "v${BuildConfig.VERSION_NAME} (b${BuildConfig.VERSION_CODE}) • ${VerifiedBaseline.VERIFIED_RELEASE_TAG}"
                        }
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        text = s.appUpdateSectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = appUpdateRepo,
                        onValueChange = { appUpdateRepo = it },
                        label = { Text(s.labelAppUpdateRepo) },
                        placeholder = {
                            Text(BuildConfig.APP_GITHUB_REPO.ifBlank { "owner/repo" })
                        },
                        supportingText = { Text(s.appUpdateRepoHint) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_app_update_repo_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.labelAutoCheckAppUpdates,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.appUpdateAutoCheckSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = autoCheckAppUpdates,
                            onCheckedChange = { autoCheckAppUpdates = it },
                            modifier = Modifier.testTag("settings_auto_check_app_updates_switch"),
                        )
                    }
                    OutlinedButton(
                        onClick = { onCheckAppUpdate(appUpdateRepo) },
                        enabled = !isCheckingAppUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_check_app_update_button"),
                    ) {
                        if (isCheckingAppUpdate) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(s.btnCheckingAppUpdate)
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(s.btnCheckAppUpdate)
                        }
                    }
                }
            }

            // Sticky Bottom Action Bar
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Text(s.actionCancel)
                }
                Button(
                    onClick = {
                        val parsedPort = sshPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: sshConfig.port
                        onSave(
                            settings.copy(
                                repoOwner = owner.trim().ifBlank { VerifiedBaseline.REPO_OWNER },
                                repoName = repo.trim().ifBlank { VerifiedBaseline.REPO_NAME },
                                repoBranch = branch.trim().ifBlank { "main" },
                                autoCheckOnLaunch = autoCheck,
                                appUpdateRepo = appUpdateRepo.trim(),
                                autoCheckAppUpdates = autoCheckAppUpdates,
                                themeMode = themeMode,
                                language = language,
                            ),
                            sshConfig.copy(
                                host = sshHost.trim().ifBlank { sshConfig.host },
                                port = parsedPort,
                                username = sshUser.trim().ifBlank { sshConfig.username },
                                remotePath = sshRemotePath.trim().ifBlank { sshConfig.remotePath },
                                rememberPassword = rememberPassword,
                            ),
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_save_button"),
                ) {
                    Text(s.actionSave)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    CockpitCard(containerColor = MaterialTheme.colorScheme.surface) {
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                trailing?.invoke()
            }
            content()
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
